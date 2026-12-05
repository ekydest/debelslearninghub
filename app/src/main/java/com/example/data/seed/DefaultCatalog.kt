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
                title = "Computer Architecture & Operating Systems", contentType = "TEXT",
                bodyMarkdown = "Explore CPU, RAM, NVMe/SSD storage, motherboard buses, and how Windows/Linux manage filesystems, drivers, and system processes.",
                codeSnippet = "System Check:\n- CPU: Fetch -> Decode -> Execute cycle\n- RAM: Volatile working memory\n- Storage: Persistent NVMe / SSD partitions",
                videoUrl = "", attachmentName = "ICT_Module1_Workbook.pdf", durationMinutes = 20L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_ict_2", courseId = "course_ict_office", sectionTitle = "Module 2: Spreadsheets",
                title = "Microsoft Excel Formulas, XLOOKUP & Pivot Analysis", contentType = "CODE",
                bodyMarkdown = "Automate financial and operational reports in NGN using SUMIFS, IFERROR, XLOOKUP, and dynamic PivotTables.",
                codeSnippet = "=SUMIFS(Payments[Amount_NGN], Payments[Status], \"VERIFIED\", Payments[Academy], \"Cybersecurity\")\n=XLOOKUP(A2, Students[ID], Students[Full_Name], \"Not Found\")",
                videoUrl = "", attachmentName = "Excel_NGN_Finance_Template.xlsx", durationMinutes = 25L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_ict_3", courseId = "course_ict_office", sectionTitle = "Module 3: Documents & Databases",
                title = "Word Executive Formatting, PowerPoint & MS Access", contentType = "TEXT",
                bodyMarkdown = "Structure corporate proposals with styles and TOCs, design high-impact slide decks, and build normalized Access tables with primary keys.",
                codeSnippet = "", videoUrl = "", attachmentName = "Access_Relational_Guide.pdf", durationMinutes = 20L, orderIndex = 3L, published = true
            ),
            CourseLesson(
                id = "les_ict_4", courseId = "course_ict_office", sectionTitle = "Module 4: Maintenance",
                title = "Digital Literacy, Cloud Collaboration & PC Troubleshooting", contentType = "LAB",
                bodyMarkdown = "Diagnose boot errors, thermal throttling, DNS connectivity issues, and safe cloud backup hygiene.",
                codeSnippet = "ipconfig /flushdns\nsfc /scannow\nchkdsk C: /f",
                videoUrl = "", attachmentName = "Troubleshooting_Checklist.pdf", durationMinutes = 25L, orderIndex = 4L, published = true
            )
        ),
        "course_python_fullstack" to listOf(
            CourseLesson(
                id = "les_py_1", courseId = "course_python_fullstack", sectionTitle = "Module 1: Web Foundations",
                title = "Semantic HTML5, Modern CSS Grid & Responsive UI", contentType = "CODE",
                bodyMarkdown = "Build accessible, mobile-first layouts using Flexbox, CSS Grid, and semantic landmarks.",
                codeSnippet = "<main class=\"grid md:grid-cols-3 gap-6\">\n  <article class=\"card\">Debels Tech Academy</article>\n</main>",
                videoUrl = "", attachmentName = "HTML_CSS_Cheatsheet.pdf", durationMinutes = 25L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_py_2", courseId = "course_python_fullstack", sectionTitle = "Module 2: Python Core",
                title = "Python Functions, Data Structures & Clean Logic", contentType = "CODE",
                bodyMarkdown = "Write clean, testable Python functions with dictionaries, list comprehensions, and type hints.",
                codeSnippet = "def calculate_pass_status(score: int, pass_mark: int = 70) -> bool:\n    return score >= pass_mark",
                videoUrl = "", attachmentName = "Python_Core_Workbook.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_py_3", courseId = "course_python_fullstack", sectionTitle = "Module 3: React & State",
                title = "React.js Components, Hooks & TypeScript", contentType = "CODE",
                bodyMarkdown = "Design reusable typed React components with state hooks and API data fetching.",
                codeSnippet = "export function CourseBadge({ level }: { level: string }) {\n  return <span className=\"badge\">{level}</span>;\n}",
                videoUrl = "", attachmentName = "React_TS_Patterns.pdf", durationMinutes = 30L, orderIndex = 3L, published = true
            ),
            CourseLesson(
                id = "les_py_4", courseId = "course_python_fullstack", sectionTitle = "Module 4: REST APIs",
                title = "Node.js API Development, Validation & Security", contentType = "LAB",
                bodyMarkdown = "Create RESTful endpoints with input validation, JWT/session verification, and parameterized database queries.",
                codeSnippet = "app.post('/api/v1/enroll', requireAuth, async (req, res) => {\n  const { courseId } = req.body;\n  // Validate & insert parameterized record\n});",
                videoUrl = "", attachmentName = "API_Design_Spec.pdf", durationMinutes = 35L, orderIndex = 4L, published = true
            )
        ),
        "course_cyber_soc" to listOf(
            CourseLesson(
                id = "les_sec_1", courseId = "course_cyber_soc", sectionTitle = "Module 1: Security Pillars",
                title = "CIA Triad, Threat Actors & Authorized Ethics", contentType = "TEXT",
                bodyMarkdown = "Understand Confidentiality, Integrity, Availability, rules of engagement, and legal authorization boundaries for security testing.",
                codeSnippet = "Rules of Engagement:\n1. Written authorization required\n2. Isolated sandbox targets only\n3. Zero production disruption",
                videoUrl = "", attachmentName = "Security_Ethics_Charter.pdf", durationMinutes = 20L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_sec_2", courseId = "course_cyber_soc", sectionTitle = "Module 2: Web Security",
                title = "OWASP Top 10: SQL Injection, XSS & Broken Access Control", contentType = "CODE",
                bodyMarkdown = "Identify injection flaws in vulnerable code and remediate using parameterized queries and output encoding.",
                codeSnippet = "// Vulnerable:\n\"SELECT * FROM users WHERE email = '\" + email + \"'\"\n// Remediated (Parameterized):\n\"SELECT * FROM users WHERE email = $1\"",
                videoUrl = "", attachmentName = "OWASP_Defense_Guide.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_sec_3", courseId = "course_cyber_soc", sectionTitle = "Module 3: SOC & Forensics",
                title = "Log Analysis, Intrusion Detection & Digital Forensics", contentType = "LAB",
                bodyMarkdown = "Inspect simulated firewall and auth logs to spot brute-force anomalies and preserve forensic hash integrity.",
                codeSnippet = "sha256sum evidence_disk.img > evidence.sha256\ngrep \"Failed password\" /var/log/auth_sample.log | awk '{print $11}' | sort | uniq -c",
                videoUrl = "", attachmentName = "SOC_Playbook.pdf", durationMinutes = 30L, orderIndex = 3L, published = true
            ),
            CourseLesson(
                id = "les_sec_4", courseId = "course_cyber_soc", sectionTitle = "Module 4: Defense",
                title = "Vulnerability Assessment & Hardening Report", contentType = "TEXT",
                bodyMarkdown = "Score findings with CVSS, prioritize remediation, and communicate executive risk clearly.",
                codeSnippet = "", videoUrl = "", attachmentName = "VAPT_Report_Template.pdf", durationMinutes = 25L, orderIndex = 4L, published = true
            )
        ),
        "course_embedded_arduino" to listOf(
            CourseLesson(
                id = "les_eng_1", courseId = "course_embedded_arduino", sectionTitle = "Module 1: Electronics",
                title = "Voltage, Current, Resistors & Digital Logic Gates", contentType = "TEXT",
                bodyMarkdown = "Apply Ohm's Law (V = I * R), calculate LED current-limiting resistors, and design AND/OR/XOR combinational circuits.",
                codeSnippet = "R = (V_source - V_led) / I_led\nExample: (5.0V - 2.0V) / 0.015A = 200 Ohms -> use 220 Ohm resistor",
                videoUrl = "", attachmentName = "Electronics_Formula_Sheet.pdf", durationMinutes = 25L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_eng_2", courseId = "course_embedded_arduino", sectionTitle = "Module 2: Microcontrollers",
                title = "Arduino GPIO, PWM & Sensor Telemetry", contentType = "CODE",
                bodyMarkdown = "Program digital outputs, read analog ADC sensors, and drive servo actuators safely.",
                codeSnippet = "void setup() { pinMode(13, OUTPUT); }\nvoid loop() {\n  digitalWrite(13, HIGH);\n  delay(500);\n  digitalWrite(13, LOW);\n  delay(500);\n}",
                videoUrl = "", attachmentName = "Arduino_Pinout_Diagram.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_eng_3", courseId = "course_embedded_arduino", sectionTitle = "Module 3: Diagnostics",
                title = "PC Hardware Maintenance & Multimeter Fault Isolation", contentType = "LAB",
                bodyMarkdown = "Trace PSU rail voltages, POST beep codes, RAM seating faults, and ESD-safe repair procedures.",
                codeSnippet = "ATX Rails:\n+12V (+/-5%): 11.40V - 12.60V\n+5V  (+/-5%):  4.75V -  5.25V\n+3.3V(+/-5%):  3.14V -  3.47V",
                videoUrl = "", attachmentName = "Hardware_Bench_Guide.pdf", durationMinutes = 25L, orderIndex = 3L, published = true
            )
        ),
        "course_net_routing" to listOf(
            CourseLesson(
                id = "les_net_1", courseId = "course_net_routing", sectionTitle = "Module 1: TCP/IP",
                title = "OSI Model, IPv4 Subnetting & CIDR Calculation", contentType = "CODE",
                bodyMarkdown = "Partition enterprise IPv4 networks efficiently using subnet masks, network addresses, and broadcast bounds.",
                codeSnippet = "192.168.10.0/26 -> Mask: 255.255.255.192\nUsable hosts per subnet: 2^6 - 2 = 62 hosts",
                videoUrl = "", attachmentName = "Subnetting_Chart.pdf", durationMinutes = 30L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_net_2", courseId = "course_net_routing", sectionTitle = "Module 2: Switching & Routing",
                title = "VLAN Trunking, Inter-VLAN Routing & OSPF", contentType = "CODE",
                bodyMarkdown = "Segment campus traffic across VLANs and configure dynamic OSPF routing tables.",
                codeSnippet = "interface GigabitEthernet0/1\n switchport mode access\n switchport access vlan 20",
                videoUrl = "", attachmentName = "Routing_Topology_Lab.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_net_3", courseId = "course_net_routing", sectionTitle = "Module 3: Troubleshooting",
                title = "Wireless Security (WPA3) & Packet Path Diagnostics", contentType = "LAB",
                bodyMarkdown = "Resolve gateway, ARP, DNS, and DHCP lease conflicts systematically from Layer 1 to Layer 7.",
                codeSnippet = "ping 8.8.8.8\ntraceroute 10.0.20.1\nnslookup debelsacademy.com",
                videoUrl = "", attachmentName = "Network_Troubleshooting_SOP.pdf", durationMinutes = 25L, orderIndex = 3L, published = true
            )
        ),
        "course_ai_applied" to listOf(
            CourseLesson(
                id = "les_ai_1", courseId = "course_ai_applied", sectionTitle = "Module 1: Foundations",
                title = "Machine Learning Paradigms & Neural Networks", contentType = "TEXT",
                bodyMarkdown = "Distinguish supervised learning, unsupervised clustering, and reinforcement learning with real African fintech and agritech examples.",
                codeSnippet = "", videoUrl = "", attachmentName = "AI_Foundations_Notes.pdf", durationMinutes = 20L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_ai_2", courseId = "course_ai_applied", sectionTitle = "Module 2: Prompt Engineering",
                title = "Structured Prompting, Few-Shot & Verification", contentType = "CODE",
                bodyMarkdown = "Write deterministic prompts specifying role, constraints, schema format, and factuality checks.",
                codeSnippet = "Role: Senior Software Auditor\nTask: Review SQL query for injection risk\nOutput Format: JSON { riskLevel, fix }",
                videoUrl = "", attachmentName = "Prompt_Engineering_Playbook.pdf", durationMinutes = 25L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_ai_3", courseId = "course_ai_applied", sectionTitle = "Module 3: Practical AI",
                title = "Responsible AI Governance & Workflow Automation", contentType = "TEXT",
                bodyMarkdown = "Address data privacy, bias mitigation, hallucination verification, and human-in-the-loop quality gates.",
                codeSnippet = "", videoUrl = "", attachmentName = "AI_Ethics_Checklist.pdf", durationMinutes = 20L, orderIndex = 3L, published = true
            )
        ),
        "course_cloud_postgres" to listOf(
            CourseLesson(
                id = "les_db_1", courseId = "course_cloud_postgres", sectionTitle = "Module 1: SQL & Modeling",
                title = "Relational Normalization, Constraints & Indexing", contentType = "CODE",
                bodyMarkdown = "Design 3NF PostgreSQL schemas with foreign keys, unique constraints, and B-Tree indexes.",
                codeSnippet = "CREATE TABLE enrollments (\n  id UUID PRIMARY KEY,\n  student_id UUID NOT NULL REFERENCES profiles(id),\n  course_id UUID NOT NULL REFERENCES courses(id),\n  UNIQUE (student_id, course_id)\n);",
                videoUrl = "", attachmentName = "PostgreSQL_Schema_Guide.pdf", durationMinutes = 30L, orderIndex = 1L, published = true
            ),
            CourseLesson(
                id = "les_db_2", courseId = "course_cloud_postgres", sectionTitle = "Module 2: Linux & Cloud",
                title = "Linux Administration, Permissions & Systemd Services", contentType = "CODE",
                bodyMarkdown = "Manage chmod/chown permissions, SSH key hardening, firewall rules (ufw), and automated backups.",
                codeSnippet = "chmod 600 ~/.ssh/id_ed25519\nsudo ufw allow 443/tcp\nsudo systemctl status postgresql",
                videoUrl = "", attachmentName = "Linux_Admin_QuickRef.pdf", durationMinutes = 30L, orderIndex = 2L, published = true
            ),
            CourseLesson(
                id = "les_db_3", courseId = "course_cloud_postgres", sectionTitle = "Module 3: DevOps",
                title = "Containers, CI/CD Pipelines & Cloud Monitoring", contentType = "LAB",
                bodyMarkdown = "Package stateless services cleanly with multi-stage Dockerfiles and automated test gates.",
                codeSnippet = "FROM node:20-alpine\nWORKDIR /app\nCOPY package*.json ./\nRUN npm ci --omit=dev",
                videoUrl = "", attachmentName = "DevOps_Pipeline_Guide.pdf", durationMinutes = 30L, orderIndex = 3L, published = true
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
            passMarkPercent = 70L, maxAttempts = 3L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_python_fullstack", courseId = "course_python_fullstack", instructorId = "inst_chidi",
            title = "Full-Stack Software Engineering Final Exam", durationMinutes = 40L,
            passMarkPercent = 70L, maxAttempts = 3L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_cyber_soc", courseId = "course_cyber_soc", instructorId = "inst_ibrahim",
            title = "Cybersecurity & SOC Analyst Certification Exam", durationMinutes = 45L,
            passMarkPercent = 75L, maxAttempts = 3L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_embedded_arduino", courseId = "course_embedded_arduino", instructorId = "inst_tunde",
            title = "Computer Engineering & Arduino Final Exam", durationMinutes = 35L,
            passMarkPercent = 70L, maxAttempts = 3L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_net_routing", courseId = "course_net_routing", instructorId = "inst_ibrahim",
            title = "Enterprise Networking & TCP/IP Final Exam", durationMinutes = 35L,
            passMarkPercent = 70L, maxAttempts = 3L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_ai_applied", courseId = "course_ai_applied", instructorId = "inst_amaka",
            title = "Applied AI & Prompt Engineering Final Exam", durationMinutes = 30L,
            passMarkPercent = 70L, maxAttempts = 3L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        ),
        Examination(
            id = "exam_cloud_postgres", courseId = "course_cloud_postgres", instructorId = "inst_chidi",
            title = "PostgreSQL & Cloud DevOps Professional Exam", durationMinutes = 45L,
            passMarkPercent = 75L, maxAttempts = 3L, randomizeQuestions = true, randomizeOptions = true,
            scheduledAtText = "On-Demand", published = true
        )
    )

    val questionsByExam: Map<String, List<ExamQuestion>> = mapOf(
        "exam_ict_office" to listOf(
            ExamQuestion("q_ict_1", "exam_ict_office", "Which Excel function conditionally sums NGN amounts matching multiple criteria?", "MCQ", listOf("SUMIFS", "VLOOKUP", "CONCAT", "COUNT"), 0L, "", 25L, true),
            ExamQuestion("q_ict_2", "exam_ict_office", "RAM retains all user files permanently after power is turned off.", "TRUE_FALSE", listOf("True", "False"), 1L, "", 25L, true),
            ExamQuestion("q_ict_3", "exam_ict_office", "Which command flushes the local DNS resolver cache on Windows?", "MCQ", listOf("ipconfig /flushdns", "ping /clear", "netstat -r", "tasklist"), 0L, "", 25L, true),
            ExamQuestion("q_ict_4", "exam_ict_office", "Briefly explain why primary keys are essential in a Microsoft Access table.", "SHORT_ANSWER", emptyList(), -1L, "uniquely identify records", 25L, true)
        ),
        "exam_python_fullstack" to listOf(
            ExamQuestion("q_py_1", "exam_python_fullstack", "Which HTTP status code indicates a resource was successfully created by a POST API?", "MCQ", listOf("201 Created", "401 Unauthorized", "304 Not Modified", "502 Bad Gateway"), 0L, "", 25L, true),
            ExamQuestion("q_py_2", "exam_python_fullstack", "Untrusted student code should be executed directly on the production server for faster feedback.", "TRUE_FALSE", listOf("True", "False"), 1L, "", 25L, true),
            ExamQuestion("q_py_3", "exam_python_fullstack", "In React, which hook manages local component state?", "MCQ", listOf("useState", "useSql", "useRouter", "useCss"), 0L, "", 25L, true),
            ExamQuestion("q_py_4", "exam_python_fullstack", "Explain how server-side payment receipt verification protects an LMS from client tampering.", "SHORT_ANSWER", emptyList(), -1L, "verification admin server security", 25L, true)
        ),
        "exam_cyber_soc" to listOf(
            ExamQuestion("q_sec_1", "exam_cyber_soc", "What is the strongest defense against SQL Injection in database queries?", "MCQ", listOf("Parameterized queries / prepared statements", "Hiding table names in HTML", "Disabling HTTPS", "Client-side alerts"), 0L, "", 25L, true),
            ExamQuestion("q_sec_2", "exam_cyber_soc", "SHA-256 hashing is used in digital forensics to verify evidence integrity.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 25L, true),
            ExamQuestion("q_sec_3", "exam_cyber_soc", "Which security model enforces granting users only the minimum access required for their role?", "MCQ", listOf("Principle of Least Privilege", "Security by Obscurity", "Open Relay", "Default Permit"), 0L, "", 25L, true),
            ExamQuestion("q_sec_4", "exam_cyber_soc", "Why must cybersecurity practical labs run strictly in isolated, authorized environments?", "SHORT_ANSWER", emptyList(), -1L, "prevent unauthorized access damage", 25L, true)
        ),
        "exam_embedded_arduino" to listOf(
            ExamQuestion("q_eng_1", "exam_embedded_arduino", "According to Ohm's Law, what resistance limits current to 15mA across a 3V drop?", "MCQ", listOf("200 Ohms", "45 Ohms", "4500 Ohms", "5 Ohms"), 0L, "", 25L, true),
            ExamQuestion("q_eng_2", "exam_embedded_arduino", "PWM stands for Pulse Width Modulation and simulates analog output levels on digital pins.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 25L, true),
            ExamQuestion("q_eng_3", "exam_embedded_arduino", "Which tool prevents static electricity damage during motherboard servicing?", "MCQ", listOf("ESD wrist strap", "Soldering flux", "Wire stripper", "Optical mouse"), 0L, "", 25L, true),
            ExamQuestion("q_eng_4", "exam_embedded_arduino", "Name two standard DC voltage rails checked on an ATX power supply.", "SHORT_ANSWER", emptyList(), -1L, "12V 5V 3.3V", 25L, true)
        ),
        "exam_net_routing" to listOf(
            ExamQuestion("q_net_1", "exam_net_routing", "How many usable host IP addresses are available in a /26 IPv4 subnet?", "MCQ", listOf("62", "64", "126", "30"), 0L, "", 25L, true),
            ExamQuestion("q_net_2", "exam_net_routing", "A switch operates primarily at Layer 2 (Data Link) using MAC addresses.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 25L, true),
            ExamQuestion("q_net_3", "exam_net_routing", "Which protocol translates human-readable domain names into IP addresses?", "MCQ", listOf("DNS", "ARP", "ICMP", "SMTP"), 0L, "", 25L, true),
            ExamQuestion("q_net_4", "exam_net_routing", "Describe one security advantage of segmenting guest Wi-Fi into a separate VLAN.", "SHORT_ANSWER", emptyList(), -1L, "isolates traffic broadcast", 25L, true)
        ),
        "exam_ai_applied" to listOf(
            ExamQuestion("q_ai_1", "exam_ai_applied", "Which learning paradigm trains models on labeled input-output pairs?", "MCQ", listOf("Supervised Learning", "Unsupervised Clustering", "Static Hashing", "Packet Switching"), 0L, "", 25L, true),
            ExamQuestion("q_ai_2", "exam_ai_applied", "Providing clear output schemas and few-shot examples improves LLM response consistency.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 25L, true),
            ExamQuestion("q_ai_3", "exam_ai_applied", "What is a major risk when deploying unverified generative AI outputs in legal or medical workflows?", "MCQ", listOf("Hallucinations / fabricated facts", "Faster CPU clock", "Lower RAM usage", "Static IP exhaustion"), 0L, "", 25L, true),
            ExamQuestion("q_ai_4", "exam_ai_applied", "List two key elements of an effective structured prompt.", "SHORT_ANSWER", emptyList(), -1L, "role constraints format", 25L, true)
        ),
        "exam_cloud_postgres" to listOf(
            ExamQuestion("q_db_1", "exam_cloud_postgres", "Which SQL constraint ensures no duplicate certificate is issued for the same student and course?", "MCQ", listOf("Composite UNIQUE constraint", "ORDER BY clause", "LEFT JOIN", "TRUNCATE"), 0L, "", 25L, true),
            ExamQuestion("q_db_2", "exam_cloud_postgres", "chmod 600 grants read and write permissions exclusively to the file owner.", "TRUE_FALSE", listOf("True", "False"), 0L, "", 25L, true),
            ExamQuestion("q_db_3", "exam_cloud_postgres", "Which Linux firewall tool simplifies managing allowed TCP/UDP ports on Ubuntu servers?", "MCQ", listOf("ufw", "lsblk", "grep", "tar"), 0L, "", 25L, true),
            ExamQuestion("q_db_4", "exam_cloud_postgres", "Why should database secrets never be committed to Git repositories?", "SHORT_ANSWER", emptyList(), -1L, "credential leak unauthorized access", 25L, true)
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
            subtitle = "Lagos & Abuja Training Hubs • support@debelsacademy.com",
            body = "Address: 24 Innovation Way, Ikeja, Lagos, Nigeria\nPhone: +234 800 332 3577\nEmail: support@debelsacademy.com\nHours: Mon - Sat, 8:00 AM - 6:00 PM WAT",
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
            subtitle = "Powered by DEBELS ICT SOLUTIONS • Learn Technology. Build Skills. Earn Recognition.",
            body = "© 2026 DEBELS ICT SOLUTIONS. All rights reserved. Primary Currency: NGN (₦).",
            authorName = "Debels ICT Solutions", published = true, sortOrder = 12L
        )
    )
}
