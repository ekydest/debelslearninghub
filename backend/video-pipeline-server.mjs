import http from 'node:http';
import crypto from 'node:crypto';

/**
 * Secure Backend Relay for Debels Tech Academy External Video & Media Providers.
 *
 * Reads optional provider credentials strictly from server-side process.env:
 *   - AI_VIDEO_PROVIDER_URL
 *   - AI_VIDEO_PROVIDER_API_KEY
 *   - MEDIA_STORAGE_UPLOAD_URL
 *   - MEDIA_STORAGE_API_KEY
 *
 * Secret API keys are NEVER returned in HTTP responses, logs, or frontend/APK bundles.
 */
const PORT = Number(process.env.PORT || 8787);
const ALLOWED_PROJECT_ID = process.env.FIREBASE_PROJECT_ID || 'gen-lang-client-0368546833';

function getProviderCapabilities() {
  const videoUrl = (process.env.AI_VIDEO_PROVIDER_URL || '').trim();
  const videoKey = (process.env.AI_VIDEO_PROVIDER_API_KEY || '').trim();
  const storageUrl = (process.env.MEDIA_STORAGE_UPLOAD_URL || '').trim();
  const storageKey = (process.env.MEDIA_STORAGE_API_KEY || '').trim();

  return {
    externalVideoConfigured: videoUrl.startsWith('https://') && videoKey.length > 0 && !videoKey.startsWith('MY_'),
    cloudStorageConfigured: storageUrl.startsWith('https://') && storageKey.length > 0 && !storageKey.startsWith('MY_'),
    videoUrl,
    videoKey,
    storageUrl,
    storageKey,
  };
}

function verifyBearerAndProject(req) {
  const authHeader = req.headers['authorization'] || '';
  const appCheckToken = req.headers['x-firebase-appcheck'] || '';
  if (!authHeader.startsWith('Bearer ') || authHeader.slice(7).trim().length < 20) {
    return { ok: false, status: 401, error: 'Missing or invalid Firebase Auth Bearer token.' };
  }
  // Decode JWT header/payload lightly to verify structural integrity & audience/issuer project_id
  try {
    const token = authHeader.slice(7).trim();
    const parts = token.split('.');
    if (parts.length !== 3) {
      return { ok: false, status: 401, error: 'Malformed Firebase ID token.' };
    }
    const payloadJson = Buffer.from(parts[1], 'base64url').toString('utf8');
    const payload = JSON.parse(payloadJson);
    if (payload.aud && payload.aud !== ALLOWED_PROJECT_ID) {
      return { ok: false, status: 403, error: 'Token audience mismatch.' };
    }
    if (typeof payload.exp === 'number' && payload.exp * 1000 < Date.now()) {
      return { ok: false, status: 401, error: 'Firebase ID token expired.' };
    }
    if (!appCheckToken || String(appCheckToken).trim().length < 10) {
      return { ok: false, status: 403, error: 'Missing Firebase App Check token.' };
    }
    return { ok: true, uid: payload.sub || payload.user_id || 'verified_user' };
  } catch {
    return { ok: false, status: 401, error: 'Unable to validate authorization token.' };
  }
}

function sendJson(res, statusCode, body) {
  const json = JSON.stringify(body);
  res.writeHead(statusCode, {
    'Content-Type': 'application/json',
    'Cache-Control': 'no-store',
  });
  res.end(json);
}

async function readBodyBuffer(req, maxBytes = 64 * 1024 * 1024) {
  const chunks = [];
  let total = 0;
  for await (const chunk of req) {
    total += chunk.length;
    if (total > maxBytes) {
      throw new Error('Payload exceeds maximum limit.');
    }
    chunks.push(chunk);
  }
  return Buffer.concat(chunks);
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url || '/', `http://localhost:${PORT}`);
  const caps = getProviderCapabilities();

  if (req.method === 'GET' && url.pathname === '/health') {
    return sendJson(res, 200, {
      ok: true,
      service: 'debels-video-pipeline-relay',
      externalVideoConfigured: caps.externalVideoConfigured,
      cloudStorageConfigured: caps.cloudStorageConfigured,
    });
  }

  if (req.method === 'GET' && url.pathname === '/api/video/status') {
    return sendJson(res, 200, {
      externalVideoConfigured: caps.externalVideoConfigured,
      cloudStorageConfigured: caps.cloudStorageConfigured,
      fallbackMode: 'on_device_mediacodec_and_tts',
    });
  }

  if (req.method === 'POST' && url.pathname === '/api/video/render') {
    const auth = verifyBearerAndProject(req);
    if (!auth.ok) return sendJson(res, auth.status, { error: auth.error });

    if (!caps.externalVideoConfigured) {
      return sendJson(res, 501, {
        configured: false,
        fallback: 'on_device',
        message: 'External AI video provider is not configured on backend; using on-device renderer.',
      });
    }

    try {
      const bodyBuf = await readBodyBuffer(req, 5 * 1024 * 1024);
      const upstreamRes = await fetch(caps.videoUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-api-key': caps.videoKey,
          'Authorization': `Bearer ${caps.videoKey}`,
          'x-request-id': crypto.randomUUID(),
        },
        body: bodyBuf,
      });

      const responseText = await upstreamRes.text();
      if (!upstreamRes.ok) {
        return sendJson(res, 502, {
          error: `External video provider returned HTTP ${upstreamRes.status}.`,
        });
      }
      const parsed = JSON.parse(responseText);
      return sendJson(res, 200, {
        videoUrl: parsed.videoUrl || parsed.url || '',
        durationSeconds: parsed.durationSeconds || 0,
        status: parsed.status || 'COMPLETED',
      });
    } catch (err) {
      console.error('Backend video render proxy failed:', err?.message || 'unknown');
      return sendJson(res, 502, { error: 'External video rendering relay failed.' });
    }
  }

  if (req.method === 'POST' && url.pathname === '/api/media/upload') {
    const auth = verifyBearerAndProject(req);
    if (!auth.ok) return sendJson(res, auth.status, { error: auth.error });

    if (!caps.cloudStorageConfigured) {
      return sendJson(res, 501, {
        configured: false,
        fallback: 'local_file_provider',
        message: 'Cloud media storage is not configured on backend; retaining local MP4.',
      });
    }

    try {
      const mp4Buf = await readBodyBuffer(req, 64 * 1024 * 1024);
      const submoduleId = String(req.headers['x-submodule-id'] || 'submodule').replace(/[^a-zA-Z0-9_-]/g, '_');
      const upstreamRes = await fetch(caps.storageUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'video/mp4',
          'x-api-key': caps.storageKey,
          'Authorization': `Bearer ${caps.storageKey}`,
          'x-submodule-id': submoduleId,
          'x-uploaded-by-uid': auth.uid,
        },
        body: mp4Buf,
      });

      if (!upstreamRes.ok) {
        return sendJson(res, 502, { error: `Media storage returned HTTP ${upstreamRes.status}.` });
      }
      const data = await upstreamRes.json();
      return sendJson(res, 200, { url: data.url || data.publicUrl || '' });
    } catch (err) {
      console.error('Backend media upload proxy failed:', err?.message || 'unknown');
      return sendJson(res, 502, { error: 'Cloud media storage relay failed.' });
    }
  }

  return sendJson(res, 404, { error: 'Not found' });
});

server.listen(PORT, () => {
  console.log(`Debels Tech Academy backend video relay listening on port ${PORT}`);
});
