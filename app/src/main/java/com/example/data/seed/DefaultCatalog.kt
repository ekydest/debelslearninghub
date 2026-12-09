package com.example.data.seed

import com.example.data.model.Academy
import com.example.data.model.CertificateTier
import com.example.data.model.CmsContent
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.CourseLevel
import com.example.data.model.ExamQuestion
import com.example.data.model.Examination
import com.example.data.model.PracticalLab
import com.example.data.model.PricingPlan

object DefaultCatalog {

    val academies: List<Academy> = listOf(
        Academy(
            id = "acad_a",
            code = "A",
            title = "ICT Fundamentals",
            description = "Master essential computing literacy, office productivity suites, digital collaboration, and PC troubleshooting.",
            iconName = "computer",
            topics = listOf(
                "Introduction to Computers",
                "Computer Appreciation",
                "Microsoft Word",
                "Microsoft Excel",
                "Microsoft PowerPoint",
                "Microsoft Access",
                "Internet & Digital Literacy",
                "Computer Troubleshooting"
            ),
            published = true,
            sortOrder = 1L
        ),
        Academy(
            id = "acad_b",
            code = "B",
            title = "Programming & Software Development",
            description = "Build production web, backend, and mobile software using modern languages, APIs, and engineering principles.",
            iconName = "code",
            topics = listOf(
                "HTML", "CSS", "JavaScript", "Python", "Java", "C++", "PHP",
                "React.js", "Node.js", "Software Engineering", "API Development"
            ),
            published = true,
            sortOrder = 2L
        ),
        Academy(
            id = "acad_c",
            code = "C",
            title = "Cybersecurity",
            description = "Train in ethical hacking, defensive operations, vulnerability assessment, and digital forensics inside isolated sandboxes.",
            iconName = "security",
            topics = listOf(
                "Cybersecurity Fundamentals",
                "Ethical Hacking Fundamentals",
                "Network Security",
                "Web Application Security",
                "Digital Forensics",
                "Security Operations Fundamentals",
                "Vulnerability Assessment",
                "Security Awareness"
            ),
            published = true,
            sortOrder = 3L
        ),
        Academy(
            id = "acad_d",
            code = "D",
            title = "Computer Engineering",
            description = "Understand hardware architecture, digital electronics, microcontrollers, Arduino, robotics, and embedded diagnostics.",
            iconName = "memory",
            topics = listOf(
                "Computer Hardware",
                "Computer Architecture",
                "Electronics Fundamentals",
                "Digital Electronics",
                "Microcontrollers",
                "Arduino",
                "Robotics",
                "Embedded Systems",
                "Computer Maintenance",
                "Hardware Troubleshooting"
            ),
            published = true,
            sortOrder = 4L
        ),
        Academy(
            id = "acad_e",
            code = "E",
            title = "Networking",
            description = "Design, configure, and troubleshoot enterprise LAN/WAN infrastructures, TCP/IP routing, and wireless systems.",
            iconName = "router",
            topics = listOf(
                "Networking Fundamentals",
                "TCP/IP",
                "LAN and WAN",
                "Routing and Switching",
                "Network Administration",
                "Wireless Networking",
                "Network Troubleshooting"
            ),
            published = true,
            sortOrder = 5L
        ),
        Academy(
            id = "acad_f",
            code = "F",
            title = "Artificial Intelligence",
            description = "Explore machine learning foundations, prompt engineering, generative AI workflows, and practical AI applications.",
            iconName = "psychology",
            topics = listOf(
                "Introduction to AI",
                "Generative AI",
                "Machine Learning Fundamentals",
                "AI Tools",
                "Prompt Engineering",
                "Practical AI Applications"
            ),
            published = true,
            sortOrder = 6L
        ),
        Academy(
            id = "acad_g",
            code = "G",
            title = "Database & Cloud Engineering",
            description = "Architect relational databases, administer Linux servers, and automate cloud & DevOps pipelines.",
            iconName = "cloud",
            topics = listOf(
                "SQL",
                "PostgreSQL",
                "MySQL",
                "Database Administration",
                "Linux",
                "Cloud Computing",
                "DevOps Fundamentals"
            ),
            published = true,
            sortOrder = 7L
        )
    )

    val courses: List<Course> = listOf(
        Course(
            id = "course_ict_office",
            academyId = "acad_a",
            academyName = "ICT Fundamentals",
            title = "Professional ICT & Office Productivity Mastery",
            summary = "Complete foundation covering Computer Appreciation, Microsoft Word, Excel formulas & pivot tables, PowerPoint, Access databases, and workplace digital literacy.",
            level = CourseLevel.BEGINNER.name,
            durationHours = 18L,
            priceNgn = 0L,
            certificateTier = CertificateTier.STANDARD.name,
            instructorId = "inst_deborah",
            instructorName = "Engr. Deborah Adeyemi",
            prerequisites = "None — ideal for beginners and career starters",
            lessonCount = 4L,
            published = true
        ),
        Course(
            id = "course_python_fullstack",
            academyId = "acad_b",
            academyName = "Programming & Software Development",
            title = "Full-Stack Software Engineering (Python, React & APIs)",
            summary = "Hands-on software engineering curriculum spanning HTML/CSS/JS, Python backend logic, React.js state management, Node.js REST APIs, and clean architecture.",
            level = CourseLevel.INTERMEDIATE.name,
            durationHours = 42L,
            priceNgn = 0L,
            certificateTier = CertificateTier.PREMIUM.name,
            instructorId = "inst_chidi",
            instructorName = "Chidi Nwosu",
            prerequisites = "Basic computer literacy",
            lessonCount = 4L,
            published = true
        ),
        Course(
            id = "course_cyber_soc",
            academyId = "acad_c",
            academyName = "Cybersecurity",
            title = "Ethical Hacking & Security Operations (SOC) Analyst",
            summary = "Authorized isolated security training covering threat modeling, OWASP web vulnerabilities, packet forensics, vulnerability assessment, and incident defense.",
            level = CourseLevel.ADVANCED.name,
            durationHours = 36L,
            priceNgn = 0L,
            certificateTier = CertificateTier.PROFESSIONAL.name,
            instructorId = "inst_ibrahim",
            instructorName = "Ibrahim Musa, CISSP",
            prerequisites = "Networking Fundamentals or basic Linux CLI",
            lessonCount = 4L,
            published = true
        ),
        Course(
            id = "course_embedded_arduino",
            academyId = "acad_d",
            academyName = "Computer Engineering",
            title = "Embedded Systems, Arduino & Hardware Engineering",
            summary = "Bridge digital electronics and microcontrollers: Ohm's law, logic gates, Arduino GPIO programming, sensor telemetry, and PC hardware troubleshooting.",
            level = CourseLevel.INTERMEDIATE.name,
            durationHours = 28L,
            priceNgn = 0L,
            certificateTier = CertificateTier.PREMIUM.name,
            instructorId = "inst_tunde",
            instructorName = "Engr. Tunde Bakare",
            prerequisites = "Introduction to Computers",
            lessonCount = 3L,
            published = true
        ),
        Course(
            id = "course_net_routing",
            academyId = "acad_e",
            academyName = "Networking",
            title = "Enterprise Networking, TCP/IP & Routing Administration",
            summary = "Master OSI & TCP/IP layers, IPv4 subnetting, VLAN switching, static/OSPF routing, wireless security, and systematic network fault diagnostics.",
            level = CourseLevel.INTERMEDIATE.name,
            durationHours = 30L,
            priceNgn = 0L,
            certificateTier = CertificateTier.PREMIUM.name,
            instructorId = "inst_ibrahim",
            instructorName = "Ibrahim Musa, CISSP",
            prerequisites = "Computer Appreciation",
            lessonCount = 3L,
            published = true
        ),
        Course(
            id = "course_ai_applied",
            academyId = "acad_f",
            academyName = "Artificial Intelligence",
            title = "Applied Generative AI & Machine Learning Foundations",
            summary = "Learn supervised/unsupervised ML concepts, structured prompt engineering, ethical AI governance, and automating workflows with modern AI tools.",
            level = CourseLevel.BEGINNER.name,
            durationHours = 20L,
            priceNgn = 0L,
            certificateTier = CertificateTier.STANDARD.name,
            instructorId = "inst_amaka",
            instructorName = "Dr. Amaka Eze",
            prerequisites = "Basic digital literacy",
            lessonCount = 3L,
            published = true
        ),
        Course(
            id = "course_cloud_postgres",
            academyId = "acad_g",
            academyName = "Database & Cloud Engineering",
            title = "PostgreSQL Administration, Linux & Cloud DevOps",
            summary = "Production relational database design, SQL indexing, PostgreSQL/MySQL administration, Linux permissions, Docker containers, and CI/CD pipelines.",
            level = CourseLevel.PROFESSIONAL.name,
            durationHours = 40L,
            priceNgn = 0L,
            certificateTier = CertificateTier.PROFESSIONAL.name,
            instructorId = "inst_chidi",
            instructorName = "Chidi Nwosu",
            prerequisites = "Programming or Networking Fundamentals",
            lessonCount = 3L,
            published = true
        )
    )

    val lessonsByCourse: Map<String, List<CourseLesson>> = mapOf(
        "course_ict_office" to listOf(
            CourseLesson(
                id = "les_ict_1", courseId = "course_ict_office", sectionTitle = "Module 1: Core Systems",
                title = "Computer Architecture & Operating Systems", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Hardware vs Software Architecture
                    |A modern workstation pairs the Central Processing Unit (CPU), Random Access Memory (RAM), non-volatile NVMe/SSD storage, motherboard buses, and input/output peripherals. Every instruction passes through the Fetch -> Decode -> Execute cycle inside the CPU's ALU and Control Unit.
                    |
                    |2. Memory Hierarchy & Data Persistence
                    |• Registers & L1/L2/L3 Cache: Ultra-fast SRAM inside the processor.
                    |• RAM (DDR4/DDR5): Volatile working memory cleared when power turns off.
                    |• NVMe / SSD Storage: Persistent flash storage retaining OS files and documents.
                    |
                    |3. Operating System Duties
                    |Windows, Linux, and macOS schedule CPU threads, manage virtual memory paging, enforce user permissions, organize hierarchical NTFS/ext4 file systems, and load signed device drivers safely.
                    |
                    |Key Exam Takeaway: RAM is volatile (temporary), whereas SSD/HDD storage is persistent; backups protect against hardware failure and ransomware.
                """.trimMargin(),
                codeSnippet = "System Check:\n- CPU: Fetch -> Decode -> Execute cycle\n- RAM: Volatile working memory (clears on power off)\n- Storage: Persistent NVMe / SSD partitions\n- OS Tasks: Process scheduling, file systems, device drivers",
                videoUrl = "debels://video/course_ict_office/les_ict_1",
                attachmentName = "ICT_Module1_Workbook.pdf", durationMinutes = 20L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_ict_2", courseId = "course_ict_office", sectionTitle = "Module 2: Spreadsheets",
                title = "Microsoft Excel Formulas, XLOOKUP & Pivot Analysis", contentType = "CODE",
                bodyMarkdown = """
                    |1. Conditional Financial Aggregation in NGN
                    |When reconciling tuition or Moniepoint MFB bank deposits across academies, use SUMIFS rather than manual filtering. SUMIFS evaluates multiple criteria simultaneously (e.g., Status = "VERIFIED" AND Academy = "Cybersecurity").
                    |
                    |2. Modern Lookup Functions (XLOOKUP vs VLOOKUP)
                    |XLOOKUP searches any column left or right, defaults to an exact match, and accepts a built-in fallback string ("Not Found") so dashboards stay clean without nesting IFERROR everywhere.
                    |
                    |3. Dynamic PivotTables & Data Validation
                    |Convert raw tabular ranges into named Excel Tables (Ctrl + T), enforce dropdown Data Validation for payment statuses, and summarize monthly revenue in seconds using PivotTables and Slicers.
                    |
                    |Key Exam Takeaway: Always lock reference ranges with absolute addressing (${'$'}C${'$'}2:${'$'}C${'$'}50) before dragging formulas down rows.
                """.trimMargin(),
                codeSnippet = "=SUMIFS(Payments[Amount_NGN], Payments[Status], \"VERIFIED\", Payments[Academy], \"Cybersecurity\")\n=XLOOKUP(A2, Students[ID], Students[Full_Name], \"Not Found\")\n=SUMIF(D2:D50, \"VERIFIED\", C2:C50)",
                videoUrl = "debels://video/course_ict_office/les_ict_2",
                attachmentName = "Excel_NGN_Finance_Template.xlsx", durationMinutes = 25L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_ict_3", courseId = "course_ict_office", sectionTitle = "Module 3: Documents & Databases",
                title = "Word Executive Formatting, PowerPoint & MS Access", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Structured Documents in Microsoft Word
                    |Never format headings manually with ad-hoc font sizes. Apply built-in Heading 1, Heading 2, and Body styles so Word automatically generates clickable Tables of Contents, consistent headers/footers, and accessible PDF exports.
                    |
                    |2. High-Impact PowerPoint Presentations
                    |Follow the 6x6 rule (max 6 bullets per slide, 6 words per bullet), use high-contrast typography, and use visual charts instead of dense paragraphs.
                    |
                    |3. Relational Tables in Microsoft Access
                    |Unlike spreadsheets, relational databases eliminate duplicate data by assigning a unique Primary Key (e.g., Student_ID) to every record and linking tables with Foreign Keys.
                    |
                    |Key Exam Takeaway: Primary Keys guarantee each row in an Access table is uniquely identifiable and prevent orphan duplicate records.
                """.trimMargin(),
                codeSnippet = "Students Table:\n  [PK] StudentID (AutoNumber)\n  FullName (Short Text, Required)\n  Email (Short Text, Indexed Unique)\n\nEnrollments Table:\n  [PK] EnrollmentID\n  [FK] StudentID -> Students.StudentID",
                videoUrl = "debels://video/course_ict_office/les_ict_3",
                attachmentName = "Access_Relational_Guide.pdf", durationMinutes = 20L, orderIndex = 3L, published = true
            ),
            CourseLesson(
                id = "les_ict_4", courseId = "course_ict_office", sectionTitle = "Module 4: Maintenance",
                title = "Digital Literacy, Cloud Collaboration & PC Troubleshooting", contentType = "LAB",
                bodyMarkdown = """
                    |1. Systematic Network & OS Troubleshooting
                    |Follow a structured diagnostic order: verify physical cables/Wi-Fi, renew DHCP IP lease, flush stale DNS resolver caches (`ipconfig /flushdns`), and run system file integrity scans (`sfc /scannow`).
                    |
                    |2. Thermal & Storage Hygiene
                    |Keep at least 15% free SSD capacity for wear-leveling and swap performance, monitor cooling vents for dust buildup, and disable unnecessary startup programs.
                    |
                    |3. Cloud Collaboration & 3-2-1 Backup Rule
                    |Maintain 3 copies of vital work across 2 different media types, with 1 offsite encrypted cloud copy and Two-Factor Authentication (2FA) enabled.
                    |
                    |Key Exam Takeaway: `ipconfig /flushdns` clears stale local DNS records when websites move servers or fail to resolve.
                """.trimMargin(),
                codeSnippet = "ipconfig /flushdns\nipconfig /release && ipconfig /renew\nsfc /scannow\nchkdsk C: /f",
                videoUrl = "debels://video/course_ict_office/les_ict_4",
                attachmentName = "Troubleshooting_Checklist.pdf", durationMinutes = 25L, orderIndex = 4L, published = true
            )
        ),
        "course_python_fullstack" to listOf(
            CourseLesson(
                id = "les_py_1", courseId = "course_python_fullstack", sectionTitle = "Module 1: Web Foundations",
                title = "Semantic HTML5, Modern CSS Grid & Responsive UI", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Semantic HTML5 Landmarks
                    |Use `<header>`, `<nav>`, `<main>`, `<article>`, and `<footer>` instead of generic `<div>` containers. Screen readers, search engines, and assistive tools rely on semantic tags and `alt` attributes for accessibility.
                    |
                    |2. Flexbox vs CSS Grid
                    |Use Flexbox (`display: flex`) for one-dimensional rows/columns (navbars, button groups) and CSS Grid (`display: grid`) for two-dimensional responsive card galleries.
                    |
                    |3. Mobile-First Breakpoints
                    |Start styling for 360px portrait viewports, then progressively expand layouts at `768px` and `1024px` using relative `rem` units and fluid containers.
                """.trimMargin(),
                codeSnippet = "<main class=\"grid md:grid-cols-3 gap-6\">\n  <article class=\"card\">\n    <h2>Debels Tech Academy</h2>\n    <p>Accessible semantic structure</p>\n  </article>\n</main>",
                videoUrl = "debels://video/course_python_fullstack/les_py_1",
                attachmentName = "HTML_CSS_Cheatsheet.pdf", durationMinutes = 25L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_py_2", courseId = "course_python_fullstack", sectionTitle = "Module 2: Python Core",
                title = "Python Functions, Data Structures & Clean Logic", contentType = "CODE",
                bodyMarkdown = """
                    |1. Pure Functions & Type Annotations
                    |Writing clean backend code starts with small, single-responsibility functions using explicit type hints (`score: int -> str`) and early input validation guards.
                    |
                    |2. Core Collections: Lists, Dicts, Sets
                    |• `dict` provides O(1) average lookup for mapping student IDs to enrollment records.
                    |• `set` enforces uniqueness when tracking completed lesson IDs.
                    |• List comprehensions filter and transform collections cleanly.
                    |
                    |3. Defensive Boundary Checks
                    |Always guard against out-of-range inputs (like negative exam scores or scores > 100) before computing pass/fail thresholds.
                """.trimMargin(),
                codeSnippet = "def evaluate_candidate(score: int, pass_mark: int = 70) -> str:\n    if score < 0 or score > 100:\n        raise ValueError(\"Score must be between 0 and 100\")\n    return \"PASS\" if score >= pass_mark else \"RETRY\"",
                videoUrl = "debels://video/course_python_fullstack/les_py_2",
                attachmentName = "Python_Core_Workbook.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_py_3", courseId = "course_python_fullstack", sectionTitle = "Module 3: React & State",
                title = "React.js Components, Hooks & TypeScript", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Declarative Component Architecture
                    |React renders UI as a deterministic function of state and props. Split pages into small presentational components paired with custom data hooks.
                    |
                    |2. Mastering Hooks (`useState`, `useEffect`, `useMemo`)
                    |`useState` stores interactive local state (form inputs, filters), while `useEffect` synchronizes external API subscriptions with cleanup functions to prevent memory leaks.
                    |
                    |3. TypeScript Safety
                    |Define strict interfaces for Course, Enrollment, and Payment payloads so mismatched API fields are caught at compile time.
                """.trimMargin(),
                codeSnippet = "export function CourseBadge({ level }: { level: 'BEGINNER' | 'INTERMEDIATE' }) {\n  const [selected, setSelected] = React.useState(false);\n  return <button onClick={() => setSelected(!selected)}>{level}</button>;\n}",
                videoUrl = "debels://video/course_python_fullstack/les_py_3",
                attachmentName = "React_TS_Patterns.pdf", durationMinutes = 30L, orderIndex = 3L, published = true
            ),
            CourseLesson(
                id = "les_py_4", courseId = "course_python_fullstack", sectionTitle = "Module 4: REST APIs",
                title = "Node.js API Development, Validation & Security", contentType = "LAB",
                bodyMarkdown = """
                    |1. RESTful Endpoints & HTTP Status Codes
                    |Return `200 OK` for reads, `201 Created` when a POST creates a new enrollment or payment record, `400 Bad Request` for malformed input, `401 Unauthorized` when missing a session token, and `403 Forbidden` for insufficient role permissions.
                    |
                    |2. Server-Side Payment & Role Integrity
                    |Never trust client-submitted price totals or `"verified": true` flags. Always recalculate NGN totals on the server and verify bank receipts via authenticated Admin endpoints.
                    |
                    |3. Safe Sandboxing
                    |Never execute untrusted user code with `eval()` or raw shell calls on production servers; use static analysis or isolated ephemeral sandboxes.
                """.trimMargin(),
                codeSnippet = "app.post('/api/v1/enroll', requireAuth, async (req, res) => {\n  const { courseId } = req.body;\n  // Validate schema, verify course exists, insert parameterized row\n  return res.status(201).json({ status: 'ENROLLED', courseId });\n});",
                videoUrl = "debels://video/course_python_fullstack/les_py_4",
                attachmentName = "API_Design_Spec.pdf", durationMinutes = 35L, orderIndex = 4L, published = true
            )
        ),
        "course_cyber_soc" to listOf(
            CourseLesson(
                id = "les_sec_1", courseId = "course_cyber_soc", sectionTitle = "Module 1: Security Pillars",
                title = "CIA Triad, Threat Actors & Authorized Ethics", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. The CIA Triad & Least Privilege
                    |• Confidentiality: Prevent unauthorized disclosure via encryption and RBAC.
                    |• Integrity: Guarantee data hasn't been tampered with using cryptographic hashes (SHA-256) and signatures.
                    |• Availability: Ensure resilient uptime against DoS and hardware faults.
                    |
                    |2. Principle of Least Privilege
                    |Grant every user, admin, and microservice strictly the minimum permissions necessary for its duties.
                    |
                    |3. Authorized Security Rules of Engagement
                    |Ethical security assessments require explicit written authorization and must run exclusively inside isolated sandbox targets to prevent damage or legal violations.
                """.trimMargin(),
                codeSnippet = "Rules of Engagement:\n1. Explicit written scope authorization required\n2. Isolated sandbox targets only\n3. Zero unauthorized production probing",
                videoUrl = "debels://video/course_cyber_soc/les_sec_1",
                attachmentName = "Security_Ethics_Charter.pdf", durationMinutes = 20L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_sec_2", courseId = "course_cyber_soc", sectionTitle = "Module 2: Web Security",
                title = "OWASP Top 10: SQL Injection, XSS & Broken Access Control", contentType = "CODE",
                bodyMarkdown = """
                    |1. Preventing SQL Injection (SQLi)
                    |Concatenating user input directly into SQL strings lets attackers alter query logic. Parameterized queries (prepared statements using `?` or `$1`) strictly separate SQL code from untrusted data values.
                    |
                    |2. Broken Access Control & IDOR
                    |Always enforce ownership checks (`existing.userId == auth.uid`) and server-side role guards on every API route and Firestore security rule.
                    |
                    |3. Cross-Site Scripting (XSS)
                    |Encode untrusted user output and enforce strict Content Security Policy (CSP) headers instead of injecting raw HTML strings.
                """.trimMargin(),
                codeSnippet = "// Vulnerable:\n\"SELECT * FROM students WHERE email = '\" + email + \"'\"\n\n// Remediated (Parameterized):\n\"SELECT * FROM students WHERE email = $1\"",
                videoUrl = "debels://video/course_cyber_soc/les_sec_2",
                attachmentName = "OWASP_Defense_Guide.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_sec_3", courseId = "course_cyber_soc", sectionTitle = "Module 3: SOC & Forensics",
                title = "Log Analysis, Intrusion Detection & Digital Forensics", contentType = "LAB",
                bodyMarkdown = """
                    |1. Preserving Evidence Integrity
                    |Before inspecting any captured disk image or log archive, compute and record a cryptographic SHA-256 digest (`sha256sum`) to prove chain-of-custody integrity.
                    |
                    |2. Spotting Brute-Force & Credential Stuffing
                    |Security Operations (SOC) analysts correlate failed authentication bursts by source IP, timestamp spikes, and impossible travel patterns.
                    |
                    |3. Containment & Eradication
                    |Block offending IPs, rotate compromised tokens/credentials, patch the root entry vector, and document findings in an incident timeline.
                """.trimMargin(),
                codeSnippet = "sha256sum evidence_disk.img > evidence.sha256\ngrep \"Failed password\" /var/log/auth_sample.log | awk '{print $11}' | sort | uniq -c",
                videoUrl = "debels://video/course_cyber_soc/les_sec_3",
                attachmentName = "SOC_Playbook.pdf", durationMinutes = 30L, orderIndex = 3L, published = true
            ),
            CourseLesson(
                id = "les_sec_4", courseId = "course_cyber_soc", sectionTitle = "Module 4: Defense",
                title = "Vulnerability Assessment & Hardening Report", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Risk Scoring with CVSS
                    |Evaluate vulnerabilities using Base Score metrics: Attack Vector, Complexity, Privileges Required, and Impact on Confidentiality/Integrity/Availability.
                    |
                    |2. Defense-in-Depth Hardening
                    |Combine salted password hashing, brute-force rate limiting, HTTPS/TLS transport security, minimal Android permissions, and zero-trust database rules.
                    |
                    |3. Executive Reporting
                    |Translate technical findings into prioritized remediation steps with clear owners and verification tests.
                """.trimMargin(),
                codeSnippet = "Remediation Priority Matrix:\n[CRITICAL] Missing auth check on admin endpoint -> Patch immediately\n[HIGH]     No rate-limit on login endpoint      -> Add lockout guard\n[MEDIUM]   Verbose error stack trace            -> Sanitize client msg",
                videoUrl = "debels://video/course_cyber_soc/les_sec_4",
                attachmentName = "VAPT_Report_Template.pdf", durationMinutes = 25L, orderIndex = 4L, published = true
            )
        ),
        "course_embedded_arduino" to listOf(
            CourseLesson(
                id = "les_eng_1", courseId = "course_embedded_arduino", sectionTitle = "Module 1: Electronics",
                title = "Voltage, Current, Resistors & Digital Logic Gates", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Ohm's Law & Power Calculations
                    |Voltage (`V`), Current (`I` in Amps), and Resistance (`R` in Ohms) obey `V = I × R`. To protect a 2.0V LED drawing 15mA from a 5.0V source: `R = (5.0 - 2.0) / 0.015 = 200 Ohms` (use standard 220 Ohm).
                    |
                    |2. Combinational Digital Logic
                    |• AND gate outputs HIGH only when ALL inputs are HIGH.
                    |• OR gate outputs HIGH when AT LEAST ONE input is HIGH.
                    |• XOR outputs HIGH when inputs differ (foundation of binary adders).
                """.trimMargin(),
                codeSnippet = "R = (V_source - V_led) / I_led\nExample 1: (5.0V - 2.0V) / 0.015A = 200 Ohms\nExample 2: (5.0V - 2.0V) / 0.020A = 150 Ohms",
                videoUrl = "debels://video/course_embedded_arduino/les_eng_1",
                attachmentName = "Electronics_Formula_Sheet.pdf", durationMinutes = 25L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_eng_2", courseId = "course_embedded_arduino", sectionTitle = "Module 2: Microcontrollers",
                title = "Arduino GPIO, PWM & Sensor Telemetry", contentType = "CODE",
                bodyMarkdown = """
                    |1. Digital I/O & Pin Modes
                    |Configure pins once in `setup()` using `pinMode(pin, OUTPUT)` or `INPUT_PULLUP`, then drive actuators cleanly inside `loop()`.
                    |
                    |2. Pulse Width Modulation (PWM)
                    |PWM switches a digital pin on/off rapidly to vary average power—ideal for dimming LEDs, controlling DC motor speed, and driving servo angles.
                    |
                    |3. Analog-to-Digital Conversion (ADC)
                    |Read analog sensors (temperature, light LDR) via `analogRead(A0)` (0–1023 on 10-bit Arduino Uno).
                """.trimMargin(),
                codeSnippet = "void setup() { pinMode(13, OUTPUT); }\nvoid loop() {\n  digitalWrite(13, HIGH);\n  delay(500);\n  digitalWrite(13, LOW);\n  delay(500);\n}",
                videoUrl = "debels://video/course_embedded_arduino/les_eng_2",
                attachmentName = "Arduino_Pinout_Diagram.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_eng_3", courseId = "course_embedded_arduino", sectionTitle = "Module 3: Diagnostics",
                title = "PC Hardware Maintenance & Multimeter Fault Isolation", contentType = "LAB",
                bodyMarkdown = """
                    |1. ESD Safety First
                    |Static discharge above 30V can silently degrade CMOS integrated circuits. Always ground yourself with an **ESD wrist strap** before touching motherboards, CPUs, or RAM modules.
                    |
                    |2. Verifying ATX Power Supply Rails
                    |Test +12V, +5V, and +3.3V DC rails with a digital multimeter within ±5% ATX tolerance limits before replacing suspected motherboards.
                    |
                    |3. POST Beep Codes & Thermal Paste Servicing
                    |Isolate No-POST faults by testing single RAM sticks, inspecting capacitor bulging, and renewing dried CPU thermal compound.
                """.trimMargin(),
                codeSnippet = "ATX PSU Voltage Tolerance (±5%):\n+12V  -> 11.40V to 12.60V\n+5V   ->  4.75V to  5.25V\n+3.3V ->  3.14V to  3.47V",
                videoUrl = "debels://video/course_embedded_arduino/les_eng_3",
                attachmentName = "Hardware_Bench_Guide.pdf", durationMinutes = 25L, orderIndex = 3L, published = true
            )
        ),
        "course_net_routing" to listOf(
            CourseLesson(
                id = "les_net_1", courseId = "course_net_routing", sectionTitle = "Module 1: TCP/IP",
                title = "OSI Model, IPv4 Subnetting & CIDR Calculation", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. The 7-Layer OSI & 4-Layer TCP/IP Models
                    |• Layer 1 (Physical): Cables, fiber, Wi-Fi RF signals.
                    |• Layer 2 (Data Link): MAC addresses & Ethernet switches.
                    |• Layer 3 (Network): IP addresses & routers.
                    |• Layer 4 (Transport): TCP (reliable) & UDP (low-latency).
                    |• Layer 7 (Application): DNS, HTTP/HTTPS, SSH.
                    |
                    |2. IPv4 CIDR Subnetting Formula
                    |Usable hosts = `2^(32 - prefix) - 2` (subtracting network ID and broadcast address).
                    |• `/26` -> Mask `255.255.255.192` -> `2^6 - 2 = 62` usable hosts.
                    |• `/25` -> Mask `255.255.255.128` -> `2^7 - 2 = 126` usable hosts.
                """.trimMargin(),
                codeSnippet = "192.168.10.0/26 -> Mask: 255.255.255.192 (62 usable hosts)\n10.20.0.0/25    -> Mask: 255.255.255.128 (126 usable hosts)",
                videoUrl = "debels://video/course_net_routing/les_net_1",
                attachmentName = "Subnetting_Chart.pdf", durationMinutes = 30L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_net_2", courseId = "course_net_routing", sectionTitle = "Module 2: Switching & Routing",
                title = "VLAN Trunking, Inter-VLAN Routing & OSPF", contentType = "CODE",
                bodyMarkdown = """
                    |1. Why Segment Networks with VLANs?
                    |Virtual LANs separate broadcast domains logically—isolating Guest Wi-Fi from Finance servers or Student Labs—reducing broadcast congestion and containing lateral movement.
                    |
                    |2. Access vs Trunk Ports (802.1Q)
                    |Access ports carry untagged frames for one VLAN (end-user PCs). Trunk ports tag multiple VLANs across switch-to-switch or switch-to-router uplinks.
                    |
                    |3. Dynamic Routing with OSPF
                    |Routers exchange link-state advertisements to compute loop-free shortest paths automatically when a link fails.
                """.trimMargin(),
                codeSnippet = "vlan 30\n name STUDENTS_LAB\ninterface GigabitEthernet0/1\n switchport mode access\n switchport access vlan 30",
                videoUrl = "debels://video/course_net_routing/les_net_2",
                attachmentName = "Routing_Topology_Lab.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_net_3", courseId = "course_net_routing", sectionTitle = "Module 3: Troubleshooting",
                title = "Wireless Security (WPA3) & Packet Path Diagnostics", contentType = "LAB",
                bodyMarkdown = """
                    |1. DNS & Connectivity Diagnostics
                    |DNS translates domain names (debelsacademy.com) into IP addresses. Test loopback (`127.0.0.1`), default gateway (`ping`), hop path (`traceroute`), and name resolution (`nslookup`).
                    |
                    |2. Enterprise Wi-Fi Hardening
                    |Deploy WPA3-SAE or WPA2-Enterprise (802.1X RADIUS), disable WPS, separate 5GHz/6GHz channels to minimize interference, and isolate guest SSIDs.
                """.trimMargin(),
                codeSnippet = "ping 127.0.0.1\nping 8.8.8.8\ntraceroute 10.0.20.1\nnslookup debelsacademy.com",
                videoUrl = "debels://video/course_net_routing/les_net_3",
                attachmentName = "Network_Troubleshooting_SOP.pdf", durationMinutes = 25L, orderIndex = 3L, published = true
            )
        ),
        "course_ai_applied" to listOf(
            CourseLesson(
                id = "les_ai_1", courseId = "course_ai_applied", sectionTitle = "Module 1: Foundations",
                title = "Machine Learning Paradigms & Neural Networks", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Core Machine Learning Paradigms
                    |• Supervised Learning: Trains models on labeled input-output pairs (e.g., predicting credit fraud or classifying student exam answers).
                    |• Unsupervised Learning: Discovers hidden clusters or anomalies in unlabeled datasets.
                    |• Reinforcement Learning: Learns optimal sequential actions via reward signals.
                    |
                    |2. Inside Deep Neural Networks & Transformers
                    |Large Language Models (LLMs) tokenize text into vectors, use self-attention layers to weigh contextual relationships across long passages, and predict next tokens probabilistically.
                """.trimMargin(),
                codeSnippet = "ML Pipeline:\nRaw Data -> Clean & Split (Train/Val/Test) -> Train Model -> Evaluate Accuracy/F1 -> Monitor Drift",
                videoUrl = "debels://video/course_ai_applied/les_ai_1",
                attachmentName = "AI_Foundations_Notes.pdf", durationMinutes = 20L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_ai_2", courseId = "course_ai_applied", sectionTitle = "Module 2: Prompt Engineering",
                title = "Structured Prompting, Few-Shot & Verification", contentType = "CODE",
                bodyMarkdown = """
                    |1. Anatomy of a Production Prompt
                    |Reliable AI workflows specify: **Role** (domain persona), **Task** (clear objective), **Constraints** (boundaries & pass criteria), **Few-Shot Examples**, and **Output Format** (strict JSON schema).
                    |
                    |2. Grounding & Factuality
                    |Never rely on unconstrained generation for financial totals, legal rules, or medical claims—ground prompts in retrieved verified context and validate schemas programmatically.
                """.trimMargin(),
                codeSnippet = "Role: Senior Software Auditor\nConstraints: Evaluate SQL safety only; verify parameterized inputs\nOutput JSON: { \"score\": 0-100, \"feedback\": \"string\" }",
                videoUrl = "debels://video/course_ai_applied/les_ai_2",
                attachmentName = "Prompt_Engineering_Playbook.pdf", durationMinutes = 25L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_ai_3", courseId = "course_ai_applied", sectionTitle = "Module 3: Practical AI",
                title = "Responsible AI Governance & Workflow Automation", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Mitigating Hallucinations & Bias
                    |Generative models can fabricate citations or code APIs when uncertain ("hallucinations"). Always pair AI assistance with automated unit tests, human-in-the-loop review, and bias audits.
                    |
                    |2. Data Privacy & NDPR Compliance
                    |Never paste customer BVN/NIN numbers, private keys, or confidential payment slips into unapproved external public prompts.
                """.trimMargin(),
                codeSnippet = "Responsible AI Checklist:\n[x] PII redacted before inference\n[x] JSON output validated against schema\n[x] Human sign-off on high-stakes decisions",
                videoUrl = "debels://video/course_ai_applied/les_ai_3",
                attachmentName = "AI_Ethics_Checklist.pdf", durationMinutes = 20L, orderIndex = 3L, published = true
            )
        ),
        "course_cloud_postgres" to listOf(
            CourseLesson(
                id = "les_db_1", courseId = "course_cloud_postgres", sectionTitle = "Module 1: SQL & Modeling",
                title = "Relational Normalization, Constraints & Indexing", contentType = "VIDEO",
                bodyMarkdown = """
                    |1. Normalization (1NF -> 2NF -> 3NF)
                    |Eliminate repeating groups and transitive dependencies so updates happen in one canonical table without anomalies.
                    |
                    |2. Enforcing Integrity with Composite UNIQUE Constraints
                    |Prevent duplicate enrollments or duplicate certificate records at the database layer using composite `UNIQUE (student_id, course_id)` constraints and `FOREIGN KEY` references.
                    |
                    |3. B-Tree Query Indexing
                    |Create indexes on frequently filtered columns (`email`, `verification_code`, `status`) and verify query plans with `EXPLAIN ANALYZE`.
                """.trimMargin(),
                codeSnippet = "CREATE TABLE certificates (\n  id UUID PRIMARY KEY,\n  student_id UUID NOT NULL REFERENCES profiles(id),\n  course_id UUID NOT NULL REFERENCES courses(id),\n  UNIQUE (student_id, course_id)\n);",
                videoUrl = "debels://video/course_cloud_postgres/les_db_1",
                attachmentName = "PostgreSQL_Schema_Guide.pdf", durationMinutes = 30L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_db_2", courseId = "course_cloud_postgres", sectionTitle = "Module 2: Linux & Cloud",
                title = "Linux Administration, Permissions & Systemd Services", contentType = "CODE",
                bodyMarkdown = """
                    |1. File Permissions (`chmod` / `chown`)
                    |Numeric modes represent Owner, Group, Others (Read=4, Write=2, Execute=1). `chmod 600` restricts private SSH keys strictly to read/write by the owner alone.
                    |
                    |2. Server Hardening & Firewalling (`ufw`)
                    |Disable password SSH logins in favor of Ed25519 keys, close unused ports with `ufw`, and expose only required HTTPS (443) traffic.
                    |
                    |3. Automated Database Backups
                    |Schedule encrypted `pg_dump` snapshots and regularly test restore drills.
                """.trimMargin(),
                codeSnippet = "chmod 600 ~/.ssh/id_ed25519\nsudo ufw allow 443/tcp\nsudo ufw enable\nsudo systemctl status postgresql",
                videoUrl = "debels://video/course_cloud_postgres/les_db_2",
                attachmentName = "Linux_Admin_QuickRef.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_db_3", courseId = "course_cloud_postgres", sectionTitle = "Module 3: DevOps",
                title = "Containers, CI/CD Pipelines & Cloud Monitoring", contentType = "LAB",
                bodyMarkdown = """
                    |1. Reproducible Builds with Docker
                    |Multi-stage Dockerfiles separate heavy build SDKs from minimal non-root production runtime images, cutting attack surface and image size.
                    |
                    |2. Secret Hygiene & CI/CD Gates
                    |Never commit `.env` files, keystores, or database passwords into Git repositories—inject them via encrypted CI/CD Secrets managers and fail pipelines if unit tests or linters fail.
                """.trimMargin(),
                codeSnippet = "FROM node:20-alpine\nWORKDIR /app\nCOPY package*.json ./\nRUN npm ci --omit=dev\nUSER node\nCMD [\"node\", \"server.js\"]",
                videoUrl = "debels://video/course_cloud_postgres/les_db_3",
                attachmentName = "DevOps_Pipeline_Guide.pdf", durationMinutes = 30L, orderIndex = 3L, published = true
            )
        )
    )

    val labs: List<PracticalLab> = listOf(
        PracticalLab(
            id = "lab_python_grade",
            courseId = "course_python_fullstack",
            academyId = "acad_b",
            instructorId = "inst_chidi",
            title = "Lab 1: Automated Exam Grading Function (Python)",
            domain = "PROGRAMMING",
            prompt = "Write a Python function `evaluate_candidate(score)` that returns 'PASS' if score >= 70, else 'RETRY'. Include input guard for score < 0 or > 100.",
            starterCode = "def evaluate_candidate(score: int) -> str:\n    # Add bounds check and return PASS or RETRY\n    pass",
            expectedKeywords = listOf("def evaluate_candidate", "70", "PASS", "RETRY", "return"),
            isolatedModeNote = "Evaluated locally in a safe static/symbolic sandbox — zero server code execution.",
            maxPoints = 100L,
            published = true
        ),
        PracticalLab(
            id = "lab_cyber_sqli",
            courseId = "course_cyber_soc",
            academyId = "acad_c",
            instructorId = "inst_ibrahim",
            title = "Lab 2: Remediate Vulnerable Login Query (Isolated Sandbox)",
            domain = "CYBERSECURITY",
            prompt = "The query `SELECT * FROM students WHERE email = '${'$'}input'` is vulnerable to SQL Injection. Rewrite it using a parameterized placeholder (`$1` or `?`) and describe why input validation is still required.",
            starterCode = "-- Replace unsafe concatenation with parameterized SQL:\nSELECT * FROM students WHERE email = ...",
            expectedKeywords = listOf("SELECT", "WHERE", "email", "?", "$1"),
            isolatedModeNote = "Authorized defensive training sandbox. Simulated payload only — no live network probing.",
            maxPoints = 100L,
            published = true
        ),
        PracticalLab(
            id = "lab_net_subnet",
            courseId = "course_net_routing",
            academyId = "acad_e",
            instructorId = "inst_ibrahim",
            title = "Lab 3: Campus VLAN & Subnet Configuration",
            domain = "NETWORKING",
            prompt = "Configure VLAN 30 named `STUDENTS_LAB` and calculate the subnet mask & usable host count for `10.20.0.0/25`.",
            starterCode = "vlan 30\n name ...\n! Subnet mask for /25:\n! Usable hosts:",
            expectedKeywords = listOf("vlan 30", "STUDENTS_LAB", "255.255.255.128", "126"),
            isolatedModeNote = "Simulated CLI topology validator.",
            maxPoints = 100L,
            published = true
        ),
        PracticalLab(
            id = "lab_eng_led",
            courseId = "course_embedded_arduino",
            academyId = "acad_d",
            instructorId = "inst_tunde",
            title = "Lab 4: Arduino Status Blink & Resistor Calculation",
            domain = "ENGINEERING",
            prompt = "Compute the limiting resistor for a 2.0V / 20mA LED on a 5V Arduino pin, and complete the `digitalWrite` loop on pin 13.",
            starterCode = "// Resistor = (5 - 2) / 0.02 = ??? Ohms\nvoid loop() {\n  // turn pin 13 HIGH then LOW\n}",
            expectedKeywords = listOf("150", "digitalWrite", "13", "HIGH", "LOW"),
            isolatedModeNote = "Virtual microcontroller circuit check.",
            maxPoints = 100L,
            published = true
        ),
        PracticalLab(
            id = "lab_ict_excel",
            courseId = "course_ict_office",
            academyId = "acad_a",
            instructorId = "inst_deborah",
            title = "Lab 5: NGN Tuition Reconciliation Formula",
            domain = "PROGRAMMING",
            prompt = "Write an Excel formula that sums column `C2:C50` only where Status in `D2:D50` equals `\"VERIFIED\"`.",
            starterCode = "=SUMIF(...)",
            expectedKeywords = listOf("SUMIF", "D2:D50", "VERIFIED", "C2:C50"),
            isolatedModeNote = "Spreadsheet syntax evaluator.",
            maxPoints = 100L,
            published = true
        ),
        PracticalLab(
            id = "lab_db_sql",
            courseId = "course_cloud_postgres",
            academyId = "acad_g",
            instructorId = "inst_chidi",
            title = "Lab 6: PostgreSQL Certificate Constraint Design",
            domain = "CLOUD",
            prompt = "Write a SQL `CREATE TABLE` or `ALTER TABLE` statement adding a `UNIQUE` constraint on `(student_id, course_id)` to prevent duplicate certificate issuance.",
            starterCode = "ALTER TABLE certificates\nADD CONSTRAINT ...",
            expectedKeywords = listOf("UNIQUE", "student_id", "course_id"),
            isolatedModeNote = "Schema verification sandbox.",
            maxPoints = 100L,
            published = true
        ),
        PracticalLab(
            id = "lab_ai_prompt",
            courseId = "course_ai_applied",
            academyId = "acad_f",
            instructorId = "inst_amaka",
            title = "Lab 7: Structured AI Evaluation Prompt",
            domain = "AI",
            prompt = "Draft a deterministic prompt instructing a model to grade a networking summary with explicit Role, Constraints, and JSON output keys (`score`, `feedback`).",
            starterCode = "Role: ...\nConstraints: ...\nOutput JSON:",
            expectedKeywords = listOf("Role", "Constraints", "score", "feedback"),
            isolatedModeNote = "Prompt structure rubric evaluator.",
            maxPoints = 100L,
            published = true
        )
    )

    val examinations: List<Examination> = listOf(
        Examination(
            id = "exam_ict_office", courseId = "course_ict_office", instructorId = "inst_deborah",
            title = "ICT Fundamentals Certification Exam", durationMinutes = 25L,
            passMarkPercent = 70L, maxAttempts = 5L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_python_fullstack", courseId = "course_python_fullstack", instructorId = "inst_chidi",
            title = "Full-Stack Software Engineering Final Exam", durationMinutes = 40L,
            passMarkPercent = 70L, maxAttempts = 5L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_cyber_soc", courseId = "course_cyber_soc", instructorId = "inst_ibrahim",
            title = "Cybersecurity & SOC Analyst Certification Exam", durationMinutes = 45L,
            passMarkPercent = 75L, maxAttempts = 5L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_embedded_arduino", courseId = "course_embedded_arduino", instructorId = "inst_tunde",
            title = "Computer Engineering & Arduino Final Exam", durationMinutes = 35L,
            passMarkPercent = 70L, maxAttempts = 5L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_net_routing", courseId = "course_net_routing", instructorId = "inst_ibrahim",
            title = "Enterprise Networking & TCP/IP Final Exam", durationMinutes = 35L,
            passMarkPercent = 70L, maxAttempts = 5L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_ai_applied", courseId = "course_ai_applied", instructorId = "inst_amaka",
            title = "Applied AI & Prompt Engineering Final Exam", durationMinutes = 30L,
            passMarkPercent = 70L, maxAttempts = 5L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_cloud_postgres", courseId = "course_cloud_postgres", instructorId = "inst_chidi",
            title = "PostgreSQL & Cloud DevOps Professional Exam", durationMinutes = 45L,
            passMarkPercent = 75L, maxAttempts = 5L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        )
    )

    val questionsByExam: Map<String, List<ExamQuestion>> = mapOf(
        "exam_ict_office" to listOf(
            ExamQuestion("q_ict_1", "exam_ict_office", "Which Excel function conditionally sums NGN amounts matching multiple criteria?", "MCQ", listOf("SUMIFS", "VLOOKUP", "CONCAT", "COUNT"), 0L, "", 20L, true),
            ExamQuestion("q_ict_2", "exam_ict_office", "RAM retains all user files permanently after power is turned off.", "TRUE_FALSE", listOf("True", "False"), 1L, "", 20L, true),
            ExamQuestion("q_ict_3", "exam_ict_office", "Which command flushes the local DNS resolver cache on Windows?", "MCQ", listOf("ipconfig /flushdns", "ping /clear", "netstat -r", "tasklist"), 0L, "", 20L, true),
            ExamQuestion("q_ict_4", "exam_ict_office", "Which Excel lookup function replaces VLOOKUP with left/right search and built-in fallback values?", "MCQ", listOf("XLOOKUP", "MID", "LEN", "ROUND"), 0L, "", 20L, true),
            ExamQuestion("q_ict_5", "exam_ict_office", "Briefly explain why primary keys are essential in a Microsoft Access table.", "SHORT_ANSWER", emptyList(), -1L, "unique identify duplicate record", 20L, true)
        ),
        "exam_python_fullstack" to listOf(
            ExamQuestion("q_py_1", "exam_python_fullstack", "Which HTTP status code indicates a resource was successfully created by a POST API?", "MCQ", listOf("201 Created", "401 Unauthorized", "304 Not Modified", "502 Bad Gateway"), 0L, "", 20L, true),
            ExamQuestion("q_py_2", "exam_python_fullstack", "Untrusted student code should be executed directly on the production server for faster feedback.", "TRUE_FALSE", listOf("True", "False"), 1L, "", 20L, true),
            ExamQuestion("q_py_3", "exam_python_fullstack", "In React, which hook manages local component state?", "MCQ", listOf("useState", "useSql", "useRouter", "useCss"), 0L, "", 20L, true),
            ExamQuestion("q_py_4", "exam_python_fullstack", "Which CSS layout module is specifically designed for two-dimensional rows and columns?", "MCQ", listOf("CSS Grid", "Float Left", "Line-Height", "Z-Index"), 0L, "", 20L, true),
            ExamQuestion("q_py_5", "exam_python_fullstack", "Explain how server-side payment receipt verification protects an LMS from client tampering.", "SHORT_ANSWER", emptyList(), -1L, "verification admin server security trust", 20L, true)
        ),
        "exam_cyber_soc" to listOf(
            ExamQuestion("q_sec_1", "exam_cyber_soc", "What is the strongest defense against SQL Injection in database queries?", "MCQ", listOf("Parameterized queries / prepared statements", "Hiding table names in HTML", "Disabling HTTPS", "Client-side alerts"), 0L, "", 20L, true),
            ExamQuestion("q_sec_2", "exam_cyber_soc", "SHA-256 hashing is used in digital forensics to verify evidence integrity.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 20L, true),
            ExamQuestion("q_sec_3", "exam_cyber_soc", "Which security model enforces granting users only the minimum access required for their role?", "MCQ", listOf("Principle of Least Privilege", "Security by Obscurity", "Open Relay", "Default Permit"), 0L, "", 20L, true),
            ExamQuestion("q_sec_4", "exam_cyber_soc", "Which pillar of the CIA triad protects sensitive data from unauthorized disclosure?", "MCQ", listOf("Confidentiality", "Availability", "Latency", "Compression"), 0L, "", 20L, true),
            ExamQuestion("q_sec_5", "exam_cyber_soc", "Why must cybersecurity practical labs run strictly in isolated, authorized environments?", "SHORT_ANSWER", emptyList(), -1L, "prevent unauthorized access damage legal sandbox", 20L, true)
        ),
        "exam_embedded_arduino" to listOf(
            ExamQuestion("q_eng_1", "exam_embedded_arduino", "According to Ohm's Law, what resistance limits current to 15mA across a 3V drop?", "MCQ", listOf("200 Ohms", "45 Ohms", "4500 Ohms", "5 Ohms"), 0L, "", 20L, true),
            ExamQuestion("q_eng_2", "exam_embedded_arduino", "PWM stands for Pulse Width Modulation and simulates analog output levels on digital pins.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 20L, true),
            ExamQuestion("q_eng_3", "exam_embedded_arduino", "Which tool prevents static electricity damage during motherboard servicing?", "MCQ", listOf("ESD wrist strap", "Soldering flux", "Wire stripper", "Optical mouse"), 0L, "", 20L, true),
            ExamQuestion("q_eng_4", "exam_embedded_arduino", "Which logic gate outputs HIGH only when ALL inputs are HIGH?", "MCQ", listOf("AND", "OR", "XOR", "NAND"), 0L, "", 20L, true),
            ExamQuestion("q_eng_5", "exam_embedded_arduino", "Name two standard DC voltage rails checked on an ATX power supply.", "SHORT_ANSWER", emptyList(), -1L, "12V 5V 3.3V", 20L, true)
        ),
        "exam_net_routing" to listOf(
            ExamQuestion("q_net_1", "exam_net_routing", "How many usable host IP addresses are available in a /26 IPv4 subnet?", "MCQ", listOf("62", "64", "126", "30"), 0L, "", 20L, true),
            ExamQuestion("q_net_2", "exam_net_routing", "A switch operates primarily at Layer 2 (Data Link) using MAC addresses.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 20L, true),
            ExamQuestion("q_net_3", "exam_net_routing", "Which protocol translates human-readable domain names into IP addresses?", "MCQ", listOf("DNS", "ARP", "ICMP", "SMTP"), 0L, "", 20L, true),
            ExamQuestion("q_net_4", "exam_net_routing", "What is the subnet mask corresponding to CIDR notation /25?", "MCQ", listOf("255.255.255.128", "255.255.255.0", "255.255.255.192", "255.255.254.0"), 0L, "", 20L, true),
            ExamQuestion("q_net_5", "exam_net_routing", "Describe one security advantage of segmenting guest Wi-Fi into a separate VLAN.", "SHORT_ANSWER", emptyList(), -1L, "isolate traffic broadcast segment lateral", 20L, true)
        ),
        "exam_ai_applied" to listOf(
            ExamQuestion("q_ai_1", "exam_ai_applied", "Which learning paradigm trains models on labeled input-output pairs?", "MCQ", listOf("Supervised Learning", "Unsupervised Clustering", "Static Hashing", "Packet Switching"), 0L, "", 20L, true),
            ExamQuestion("q_ai_2", "exam_ai_applied", "Providing clear output schemas and few-shot examples improves LLM response consistency.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 20L, true),
            ExamQuestion("q_ai_3", "exam_ai_applied", "What is a major risk when deploying unverified generative AI outputs in legal or medical workflows?", "MCQ", listOf("Hallucinations / fabricated facts", "Faster CPU clock", "Lower RAM usage", "Static IP exhaustion"), 0L, "", 20L, true),
            ExamQuestion("q_ai_4", "exam_ai_applied", "Why should customer BVN/NIN numbers be redacted before sending prompts to external AI APIs?", "MCQ", listOf("To protect privacy and NDPR compliance", "To increase GPU temperature", "To slow tokenization", "To remove JSON keys"), 0L, "", 20L, true),
            ExamQuestion("q_ai_5", "exam_ai_applied", "List two key elements of an effective structured prompt.", "SHORT_ANSWER", emptyList(), -1L, "role constraints format example context", 20L, true)
        ),
        "exam_cloud_postgres" to listOf(
            ExamQuestion("q_db_1", "exam_cloud_postgres", "Which SQL constraint ensures no duplicate certificate is issued for the same student and course?", "MCQ", listOf("Composite UNIQUE constraint", "ORDER BY clause", "LEFT JOIN", "TRUNCATE"), 0L, "", 20L, true),
            ExamQuestion("q_db_2", "exam_cloud_postgres", "chmod 600 grants read and write permissions exclusively to the file owner.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 20L, true),
            ExamQuestion("q_db_3", "exam_cloud_postgres", "Which Linux firewall tool simplifies managing allowed TCP/UDP ports on Ubuntu servers?", "MCQ", listOf("ufw", "lsblk", "grep", "tar"), 0L, "", 20L, true),
            ExamQuestion("q_db_4", "exam_cloud_postgres", "Why do multi-stage Dockerfiles improve production container security?", "MCQ", listOf("They exclude build SDKs and run smaller minimal images", "They expose SSH root logins", "They disable HTTPS", "They bypass database foreign keys"), 0L, "", 20L, true),
            ExamQuestion("q_db_5", "exam_cloud_postgres", "Why should database secrets never be committed to Git repositories?", "SHORT_ANSWER", emptyList(), -1L, "credential leak unauthorized access security", 20L, true)
        )
    )

    val pricingPlans: List<PricingPlan> = listOf(
        PricingPlan(
            id = "plan_standard",
            tier = CertificateTier.STANDARD.name,
            title = "Standard Certificate",
            priceNgn = 1500L,
            features = listOf(
                "Official Debels Tech Academy Digital Certificate (PDF)",
                "Unique Non-Guessable Verification ID",
                "Public QR Code Verification Link",
                "Lifetime Verification Record"
            ),
            published = true
        ),
        PricingPlan(
            id = "plan_premium",
            tier = CertificateTier.PREMIUM.name,
            title = "Premium Certificate",
            priceNgn = 3000L,
            features = listOf(
                "Everything in Standard Certificate",
                "Detailed Practical Lab & Exam Score Transcript",
                "LinkedIn & Employer Verification Badge",
                "Priority Instructor Assessment Review"
            ),
            published = true
        ),
        PricingPlan(
            id = "plan_professional",
            tier = CertificateTier.PROFESSIONAL.name,
            title = "Professional Certificate",
            priceNgn = 5000L,
            features = listOf(
                "Executive-Grade Professional Credential",
                "Verified Capstone & Security Sandbox Endorsement",
                "Official Debels ICT Solutions Seal & Transcript",
                "Career Portfolio & Internship Referral Eligibility"
            ),
            published = true
        )
    )

    val cmsContent: List<CmsContent> = listOf(
        CmsContent(
            id = "cms_about", contentType = "PAGE", slug = "about-us",
            title = "About Debels Tech Academy",
            subtitle = "A flagship technology education initiative by DEBELS ICT SOLUTIONS.",
            body = "Debels Tech Academy equips learners across Nigeria and Africa with industry-ready ICT, software engineering, cybersecurity, hardware engineering, networking, AI, and cloud engineering skills. Every graduate proves competence through practical labs and proctored assessments before earning a QR-verifiable digital certificate.",
            authorName = "Debels ICT Solutions", published = true, sortOrder = 1L
        ),
        CmsContent(
            id = "cms_announcement_1", contentType = "ANNOUNCEMENT", slug = "cohort-2026",
            title = "2026 Q4 Cohort Enrollment Open Across All 7 Academies",
            subtitle = "Affordable NGN certification starting at ₦1,500 after course & exam completion.",
            body = "Learn at your pace across ICT Fundamentals, Programming, Cybersecurity, Computer Engineering, Networking, AI, and Cloud Engineering. Pay only when you qualify for certification.",
            authorName = "Academic Registrar", published = true, sortOrder = 2L
        ),
        CmsContent(
            id = "cms_story_1", contentType = "TESTIMONIAL", slug = "story-ada",
            title = "From Zero Coding to Backend Engineer in Lagos",
            subtitle = "Adaobi Okafor — Academy B Graduate",
            body = "\"The Python and API practical labs forced me to write clean code and understand real HTTP status codes. Employers scanned my certificate QR code right during the interview!\"",
            authorName = "Adaobi Okafor", published = true, sortOrder = 3L
        ),
        CmsContent(
            id = "cms_story_2", contentType = "TESTIMONIAL", slug = "story-musa",
            title = "Landed Junior SOC Analyst Role in Abuja",
            subtitle = "Yusuf Abdullahi — Academy C Graduate",
            body = "\"Learning SQL injection remediation and log forensics in Debels' isolated sandbox gave me confidence without risking real networks.\"",
            authorName = "Yusuf Abdullahi", published = true, sortOrder = 4L
        ),
        CmsContent(
            id = "cms_blog_1", contentType = "BLOG", slug = "why-verifiable-certs-matter",
            title = "Why QR-Verifiable Credentials Matter for African Tech Talent",
            subtitle = "Technology & Careers • 4 min read",
            body = "Employers across Lagos, Nairobi, Accra, and remote global teams increasingly demand proof of practical skill alongside tamper-evident credentials. Debels Tech Academy links every issued PDF certificate to a cryptographic verification code and assessment record.",
            authorName = "Dr. Amaka Eze", published = true, sortOrder = 5L
        ),
        CmsContent(
            id = "cms_blog_2", contentType = "BLOG", slug = "isolated-cyber-labs",
            title = "Safe Ethical Hacking: Inside Isolated Training Sandboxes",
            subtitle = "Cybersecurity • 5 min read",
            body = "Responsible cybersecurity training teaches offensive awareness strictly inside contained, authorized exercises so defenders know how to harden production databases and web APIs.",
            authorName = "Ibrahim Musa, CISSP", published = true, sortOrder = 6L
        ),
        CmsContent(
            id = "cms_faq_1", contentType = "FAQ", slug = "faq-cert-eligibility",
            title = "Can I buy a certificate without completing the course and exam?",
            subtitle = "Certification Integrity Policy",
            body = "No. Payment alone never generates a certificate. You must complete required lessons, practical exercises, and pass the final examination before certification checkout unlocks.",
            authorName = "Debels Examinations Board", published = true, sortOrder = 7L
        ),
        CmsContent(
            id = "cms_faq_2", contentType = "FAQ", slug = "faq-bank-transfer",
            title = "How do I pay for certification in Nigeria?",
            subtitle = "Moniepoint MFB Bank Transfer & Direct Deposit (NGN)",
            body = "All certification fees are paid in Nigerian Naira (₦) via bank transfer or direct bank deposit to:\nAccount Name: Debels ICT Solutions\nAccount Number: 8224910078\nBank Name: Moniepoint MFB\n\nAfter paying, upload your payment receipt or deposit slip screenshot in the LMS portal. Once verified by an Admin, your QR-verifiable PDF certificate unlocks immediately.",
            authorName = "Finance Desk", published = true, sortOrder = 8L
        ),
        CmsContent(
            id = "cms_contact", contentType = "CONTACT", slug = "contact-info",
            title = "Debels ICT Solutions Headquarters",
            subtitle = "Official Website: https://debelsictsolutions.com.ng",
            body = "Address: 24 Innovation Way, Ikeja, Lagos, Nigeria\nWebsite: https://debelsictsolutions.com.ng\nPhone: +234 800 332 3577\nEmail: debelstutorials@gmail.com\nHours: Mon - Sat, 8:00 AM - 6:00 PM WAT",
            authorName = "Debels ICT Solutions", published = true, sortOrder = 9L
        ),
        CmsContent(
            id = "cms_terms", contentType = "PAGE", slug = "terms",
            title = "Terms and Conditions",
            subtitle = "Academic Integrity, Payments & Acceptable Use",
            body = "1. Authorized Learning: Cybersecurity and networking labs are strictly restricted to Debels isolated training environments.\n2. Certification Integrity: Certificates are awarded only upon verified completion of coursework and passing examinations. Fraudulent attempts result in certificate revocation.\n3. Payments: All NGN bank transfers and direct bank deposits to Debels ICT Solutions (Moniepoint MFB - 8224910078) require receipt upload and Admin verification before certificate issuance.",
            authorName = "Legal & Compliance", published = true, sortOrder = 10L
        ),
        CmsContent(
            id = "cms_privacy", contentType = "PAGE", slug = "privacy",
            title = "Privacy Policy",
            subtitle = "NDPR & Data Protection Compliance",
            body = "Debels ICT Solutions collects only the personal information needed for student identity, learning progress, bank transfer receipt verification, and public certificate verification. Private student records and payment receipts are isolated using strict role-based security rules.",
            authorName = "Data Protection Officer", published = true, sortOrder = 11L
        ),
        CmsContent(
            id = "cms_footer", contentType = "FOOTER", slug = "footer-info",
            title = "DEBELS TECH ACADEMY",
            subtitle = "Powered by DEBELS ICT SOLUTIONS • debelsictsolutions.com.ng",
            body = "© 2026 DEBELS ICT SOLUTIONS (debelsictsolutions.com.ng). All rights reserved. Primary Currency: NGN (₦).",
            authorName = "Debels ICT Solutions", published = true, sortOrder = 12L
        )
    )
}
