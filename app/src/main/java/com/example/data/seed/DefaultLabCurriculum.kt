package com.example.data.seed

import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.UnitLabActivity

/**
 * Provides 10 structured, domain-authentic practical activities for every study unit (CourseLesson)
 * so learners receive progressive live hands-on practice (0% -> 100% per unit) unless customized
 * by the Super Admin in the Lab Planner.
 */
object DefaultLabCurriculum {

    fun mergeUnitActivities(
        course: Course,
        lessons: List<CourseLesson>,
        adminPlannedActivities: List<UnitLabActivity>
    ): List<UnitLabActivity> {
        val plannedForCourse = adminPlannedActivities.filter { it.courseId == course.id }
        val result = mutableListOf<UnitLabActivity>()

        lessons.sortedBy { it.orderIndex }.forEach { lesson ->
            val defaults = defaultActivitiesForLesson(course, lesson)
            val plannedForUnit = plannedForCourse
                .filter { it.unitId == lesson.id }
                .associateBy { it.activityNumber }

            // Replace matching step numbers 1..10 with Admin-planned activities
            for (step in 1L..10L) {
                val custom = plannedForUnit[step]
                if (custom != null) {
                    result.add(custom)
                } else {
                    defaults.firstOrNull { it.activityNumber == step }?.let { result.add(it) }
                }
            }
            // Include any extra admin-planned activities numbered > 10
            plannedForCourse
                .filter { it.unitId == lesson.id && it.activityNumber > 10L }
                .sortedBy { it.activityNumber }
                .forEach { result.add(it) }
        }
        return result
    }

    fun defaultActivitiesForLesson(course: Course, lesson: CourseLesson): List<UnitLabActivity> {
        val domain = domainForCourse(course)
        val unitKey = lesson.id
        val snippetHint = lesson.codeSnippet.lines().firstOrNull { it.isNotBlank() }?.take(72).orEmpty()
        val noteConcepts = lesson.bodyMarkdown
            .split("\n")
            .map { it.trim().removePrefix("•").removePrefix("-").trim() }
            .filter { it.length in 14..110 && !it.startsWith("Key Exam", ignoreCase = true) }
            .distinct()

        val templates = domainTemplates(domain, lesson.title, snippetHint)
        return (1..10).map { index ->
            val idx = index - 1
            val (stepTitle, baseInstruction, starter, keyword) = templates[idx]
            val contextLine = noteConcepts.getOrNull(idx % noteConcepts.size.coerceAtLeast(1))
            val fullInstruction = if (!contextLine.isNullOrBlank() && index in listOf(2, 4, 6, 8)) {
                "$baseInstruction\nFocus from unit notes: $contextLine"
            } else {
                baseInstruction
            }
            UnitLabActivity(
                id = "uact_${unitKey}_$index",
                courseId = course.id,
                unitId = lesson.id,
                unitTitle = lesson.title,
                activityNumber = index.toLong(),
                title = stepTitle,
                instruction = fullInstruction,
                starterPrompt = starter,
                expectedKeyword = keyword,
                domain = domain,
                adminPlanned = false,
                published = true
            )
        }
    }

    fun domainForCourse(course: Course): String {
        val haystack = "${course.id} ${course.academyId} ${course.academyName} ${course.title}".lowercase()
        return when {
            haystack.contains("cyber") || haystack.contains("soc") || haystack.contains("acad_c") -> "CYBERSECURITY"
            haystack.contains("net") || haystack.contains("routing") || haystack.contains("acad_e") -> "NETWORKING"
            haystack.contains("arduino") || haystack.contains("embedded") || haystack.contains("hardware") || haystack.contains("acad_d") -> "ENGINEERING"
            haystack.contains("ai") || haystack.contains("acad_f") -> "AI"
            haystack.contains("cloud") || haystack.contains("postgres") || haystack.contains("sql") || haystack.contains("acad_g") -> "CLOUD"
            haystack.contains("ict") || haystack.contains("office") || haystack.contains("acad_a") -> "ICT"
            else -> "PROGRAMMING"
        }
    }

    private data class StepTemplate(
        val title: String,
        val instruction: String,
        val starter: String,
        val keyword: String
    )

    private fun domainTemplates(domain: String, unitTitle: String, snippetHint: String): List<StepTemplate> = when (domain) {
        "ICT" -> listOf(
            StepTemplate("Hardware & Storage Classification", "Classify CPU, RAM, and NVMe/SSD by volatility for $unitTitle.", "CPU: ..., RAM: volatile, SSD: ...", "volatile"),
            StepTemplate("Workbook Cell Reference Drill", "Write an absolute cell reference range covering rows 2 to 50.", "\$C\$2:\$C\$50", "$"),
            StepTemplate("Conditional NGN Formula", "Draft a SUMIFS or SUMIF formula totaling VERIFIED NGN records.", "=SUMIF(D2:D50, \"VERIFIED\", C2:C50)", "SUMIF"),
            StepTemplate("Lookup Function Implementation", "Write an XLOOKUP formula with a \"Not Found\" fallback.", "=XLOOKUP(A2, Students[ID], Students[Full_Name], \"Not Found\")", "XLOOKUP"),
            StepTemplate("Structured Heading Hierarchy", "List the Word Heading style tags required before generating a Table of Contents.", "Heading 1, Heading 2, Body", "Heading"),
            StepTemplate("Slide 6x6 Readability Audit", "Summarize a slide topic for $unitTitle using concise bullet points (<=6 words each).", "- Objective 1\n- Objective 2", "-"),
            StepTemplate("Primary Key Table Design", "Define a Primary Key column preventing duplicate student records.", "[PK] StudentID (AutoNumber)", "PK"),
            StepTemplate("DNS Cache Flush Command", "Enter the Windows CLI command to clear stale DNS entries.", "ipconfig /flushdns", "flushdns"),
            StepTemplate("System Integrity Check", "Provide the Windows command to scan and repair protected system files.", "sfc /scannow", "sfc"),
            StepTemplate("3-2-1 Backup Plan", "Outline a 3-2-1 backup strategy for $unitTitle.", "3 copies, 2 media types, 1 offsite cloud", "3")
        )
        "CYBERSECURITY" -> listOf(
            StepTemplate("Rules of Engagement Verification", "State why written scope authorization and sandbox isolation are mandatory for $unitTitle.", "Authorized written scope in isolated sandbox", "sandbox"),
            StepTemplate("CIA Triad Control Mapping", "Map one control each for Confidentiality, Integrity, and Availability.", "Confidentiality: RBAC, Integrity: SHA-256, Availability: redundancy", "Integrity"),
            StepTemplate("Evidence Chain-of-Custody Hash", "Write the Linux command to generate a SHA-256 checksum on evidence_disk.img.", "sha256sum evidence_disk.img", "sha256sum"),
            StepTemplate("SQL Injection Pattern Audit", "Identify why string concatenation in SQL queries creates an injection risk.", "Unsanitized user input alters SQL logic", "input"),
            StepTemplate("Parameterized Query Fix", "Rewrite the student lookup SQL safely using a placeholder ($1 or ?).", "SELECT * FROM students WHERE email = $1", "$1"),
            StepTemplate("IDOR Ownership Guard", "Write an ownership predicate verifying requester UID matches resource userId.", "existing.userId == request.auth.uid", "uid"),
            StepTemplate("Auth Log Anomaly Hunt", "Construct a grep/awk pipeline filtering failed authentication attempts.", "grep \"Failed password\" /var/log/auth_sample.log", "grep"),
            StepTemplate("Brute-Force Rate Limit Design", "Specify max failed login attempts and lockout window for defensive hardening.", "Max 5 attempts, 30s cooldown lockout", "attempts"),
            StepTemplate("CVSS Severity Triage", "Classify missing admin role authorization as CRITICAL/HIGH and justify.", "CRITICAL - privilege escalation impact", "CRITICAL"),
            StepTemplate("Remediation Sign-Off Checklist", "Summarize verification steps confirming $unitTitle controls work.", "Verified parameterized queries, RBAC, and TLS", "Verified")
        )
        "ENGINEERING" -> listOf(
            StepTemplate("ESD Grounding Protocol", "State the safe grounding step before handling motherboard components.", "Wear grounded ESD wrist strap", "ESD"),
            StepTemplate("Ohm's Law LED Resistor Sizing", "Calculate the series resistor for a 2V/20mA LED on a 5V pin.", "R = (5 - 2) / 0.02 = 150 Ohms", "150"),
            StepTemplate("Combinational Logic Verification", "Specify when an AND gate vs XOR gate outputs HIGH.", "AND: all inputs HIGH; XOR: inputs differ", "HIGH"),
            StepTemplate("GPIO Output Pin Setup", "Configure Arduino pin 13 as OUTPUT inside setup().", "pinMode(13, OUTPUT);", "pinMode"),
            StepTemplate("Digital Output Actuation", "Write a digitalWrite call driving pin 13 HIGH then LOW.", "digitalWrite(13, HIGH); delay(500); digitalWrite(13, LOW);", "digitalWrite"),
            StepTemplate("PWM Duty Cycle Tuning", "Set an analogWrite PWM value representing ~50% duty cycle (0-255).", "analogWrite(9, 128);", "analogWrite"),
            StepTemplate("Analog Sensor Calibration", "Read analog pin A0 into a sensorValue integer variable.", "int sensorValue = analogRead(A0);", "analogRead"),
            StepTemplate("ATX +12V Rail Tolerance Check", "Enter the valid ±5% voltage window for a +12V ATX rail.", "11.40V to 12.60V", "11.4"),
            StepTemplate("No-POST Isolation Sequence", "Outline single-RAM-stick and CMOS reset isolation steps.", "Test single RAM module, inspect capacitors", "RAM"),
            StepTemplate("Bench Safety & Thermal Service", "Document thermal paste renewal and final stability test for $unitTitle.", "Reapply thermal paste and verify temps under load", "thermal")
        )
        "NETWORKING" -> listOf(
            StepTemplate("OSI Layer Classification", "Match Switch (Layer 2) and Router (Layer 3) to their identifiers.", "Layer 2 MAC switch, Layer 3 IP router", "Layer"),
            StepTemplate("CIDR /26 Host Capacity", "Calculate usable hosts and subnet mask for 192.168.10.0/26.", "Mask 255.255.255.192, 62 usable hosts", "62"),
            StepTemplate("CIDR /25 Subnet Design", "Compute subnet mask and usable host count for 10.20.0.0/25.", "Mask 255.255.255.128, 126 hosts", "126"),
            StepTemplate("VLAN Segmentation Setup", "Create VLAN 30 named STUDENTS_LAB on a switch.", "vlan 30\n name STUDENTS_LAB", "vlan 30"),
            StepTemplate("Switch Access Port Binding", "Assign GigabitEthernet0/1 to access VLAN 30.", "switchport mode access\nswitchport access vlan 30", "switchport"),
            StepTemplate("802.1Q Trunk Link Tagging", "Configure switchport mode trunk for multi-VLAN uplinks.", "switchport mode trunk", "trunk"),
            StepTemplate("Loopback & Gateway Reachability", "Write ping commands verifying local TCP/IP stack and gateway.", "ping 127.0.0.1", "ping"),
            StepTemplate("Hop-by-Hop Path Trace", "Enter the diagnostic command to inspect every router hop to 10.0.20.1.", "traceroute 10.0.20.1", "traceroute"),
            StepTemplate("DNS Resolution Verification", "Query DNS record resolution for debelsacademy.com.", "nslookup debelsacademy.com", "nslookup"),
            StepTemplate("WPA3 Wireless Hardening", "Specify WPA3-SAE and guest VLAN isolation for $unitTitle.", "Enable WPA3-SAE, disable WPS, isolate guest VLAN", "WPA3")
        )
        "AI" -> listOf(
            StepTemplate("ML Paradigm Selection", "Distinguish Supervised vs Unsupervised learning for $unitTitle.", "Supervised uses labeled data; Unsupervised finds clusters", "Supervised"),
            StepTemplate("Train/Validation/Test Split", "Define an appropriate dataset split avoiding data leakage.", "70% train, 15% validation, 15% test", "test"),
            StepTemplate("Tokenization & Attention Check", "Explain how self-attention helps transformers weigh context.", "Self-attention weighs relationships across tokens", "attention"),
            StepTemplate("Role & Persona Framing", "Write a clear Role header for an educational grading assistant.", "Role: Senior ICT & Software Evaluator", "Role"),
            StepTemplate("Explicit Task Constraints", "Define strict grading constraints preventing hallucinated points.", "Constraints: Evaluate strictly against verified rubric", "Constraints"),
            StepTemplate("Few-Shot Example Pair", "Provide 1 concise input -> expected output few-shot pair.", "Example Input -> Output JSON", "Example"),
            StepTemplate("Strict JSON Schema Output", "Specify JSON keys (`score`, `feedback`) for automated parsing.", "{ \"score\": 85, \"feedback\": \"Clear\" }", "score"),
            StepTemplate("PII & NDPR Redaction Guard", "List sensitive identifiers that must be redacted before inference.", "Redact BVN, NIN, passwords, payment slips", "Redact"),
            StepTemplate("Hallucination Mitigation Check", "Add a verification rule requiring source-backed citations.", "Cite verified unit notes; return UNKNOWN if missing", "verified"),
            StepTemplate("Human-in-the-Loop Sign-off", "Outline final human review criteria for $unitTitle.", "Human instructor review required for edge cases", "review")
        )
        "CLOUD" -> listOf(
            StepTemplate("3NF Normalization Check", "Verify primary and foreign keys remove repeating groups for $unitTitle.", "1NF -> 2NF -> 3NF with FK references", "3NF"),
            StepTemplate("Composite Unique Constraint", "Write SQL enforcing UNIQUE (student_id, course_id) on certificates.", "UNIQUE (student_id, course_id)", "UNIQUE"),
            StepTemplate("B-Tree Query Index Creation", "Create a PostgreSQL index on verification_code for fast lookup.", "CREATE INDEX idx_cert_code ON certificates(verification_code);", "INDEX"),
            StepTemplate("Query Plan Inspection", "Inspect index scan latency using EXPLAIN ANALYZE.", "EXPLAIN ANALYZE SELECT * FROM certificates;", "EXPLAIN"),
            StepTemplate("SSH Private Key Permissions", "Restrict ~/.ssh/id_ed25519 strictly to owner read/write.", "chmod 600 ~/.ssh/id_ed25519", "600"),
            StepTemplate("UFW Firewall Rule Setup", "Allow HTTPS port 443 and enable ufw firewall.", "sudo ufw allow 443/tcp && sudo ufw enable", "443"),
            StepTemplate("PostgreSQL Backup Command", "Run a pg_dump snapshot of the debels_lms database.", "pg_dump debels_lms > backup.sql", "pg_dump"),
            StepTemplate("Multi-Stage Dockerfile Base", "Write a lightweight node:20-alpine production stage.", "FROM node:20-alpine", "FROM"),
            StepTemplate("Non-Root Container User", "Switch runtime container privileges to a non-root USER.", "USER node", "USER"),
            StepTemplate("CI/CD Secret Injection Check", "Confirm secrets are loaded from environment variables, not Git.", "Inject secrets via CI env vars, never commit .env", "env")
        )
        else -> listOf(
            StepTemplate("Semantic Landmark Structure", "Structure $unitTitle page markup using semantic `<main>` and `<article>` tags.", "<main><article>...</article></main>", "<main"),
            StepTemplate("Responsive Grid Breakpoint", "Write a CSS Grid or responsive breakpoint class for multi-column cards.", "display: grid; grid-template-columns: repeat(3, 1fr);", "grid"),
            StepTemplate("Typed Function Signature", "Declare a strongly-typed function for $unitTitle logic.", snippetHint.ifBlank { "def evaluate_candidate(score: int) -> str:" }, "def "),
            StepTemplate("Boundary Input Validation", "Add an input guard rejecting negative or >100 scores.", "if score < 0 or score > 100: raise ValueError()", "if "),
            StepTemplate("Collection Lookup Optimization", "Use a Map/dict or Set for O(1) lookup without duplicate entries.", "completed_ids = set()", "set"),
            StepTemplate("Component State Hook", "Initialize interactive component state with useState.", "const [active, setActive] = useState(false);", "useState"),
            StepTemplate("REST Status Code Mapping", "Specify HTTP 201 Created vs 400 Bad Request vs 403 Forbidden.", "201 Created, 400 Bad Request, 403 Forbidden", "201"),
            StepTemplate("Parameterized Data Write", "Ensure database writes bind parameters cleanly instead of raw string concat.", "db.query('INSERT ... VALUES ($1)', [courseId])", "$1"),
            StepTemplate("Unit Test Assertion", "Write an assertion verifying passing threshold (>= 70) behavior.", "assert evaluate_candidate(75) == 'PASS'", "assert"),
            StepTemplate("Code Review & Refactor Check", "Summarize edge-case tests and security checks completed for $unitTitle.", "Verified input validation, tests, and no eval()", "Verified")
        )
    }
}
