package com.example.data.seed

import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.CourseModule
import com.example.data.model.CourseStatus
import com.example.data.model.CourseSubmodule
import com.example.data.model.VideoReviewStatus

/**
 * Deterministic additive mapper bridging existing DefaultCatalog courses/lessons into
 * Level 2 Modules and Level 3 Submodules while providing a flagship 6-module structure
 * for Embedded Systems Engineering (including Module 3 Submodules 3.1 - 3.8).
 */
object ModularCurriculumMapper {

    fun enrichCourse(course: Course, indexHint: Int = 1): Course {
        val code = course.courseCode.ifBlank {
            when (course.id) {
                "course_ict_office" -> "DTA-101"
                "course_python_fullstack" -> "DTA-201"
                "course_cyber_soc" -> "DTA-301"
                "course_embedded_arduino" -> "DTA-401"
                "course_net_routing" -> "DTA-501"
                "course_ai_applied" -> "DTA-601"
                "course_cloud_postgres" -> "DTA-701"
                else -> "DTA-${100 + indexHint}"
            }
        }
        val category = course.category.ifBlank { course.academyName.ifBlank { "Technology" } }
        val status = course.status.ifBlank {
            if (course.published) CourseStatus.PUBLISHED.name else CourseStatus.DRAFT.name
        }
        val objectives = if (course.learningObjectives.isNotEmpty()) {
            course.learningObjectives
        } else {
            listOf(
                "Master foundational and applied principles of ${course.title}",
                "Complete hands-on submodules, video lessons, and knowledge assessments",
                "Demonstrate career-ready competence in ${course.academyName}"
            )
        }
        return course.copy(
            courseCode = code,
            category = category,
            learningObjectives = objectives,
            status = status
        )
    }

    fun defaultModulesForCourse(
        course: Course,
        lessons: List<CourseLesson>
    ): List<CourseModule> {
        if (course.id == "course_embedded_arduino") {
            return embeddedSystemsDefaultModules()
        }
        if (lessons.isEmpty()) {
            return listOf(
                CourseModule(
                    id = "mod_${course.id}_1",
                    courseId = course.id,
                    title = "Module 1: Core Foundations",
                    description = "Foundational principles and introductory workflow for ${course.title}.",
                    learningObjectives = listOf("Understand core concepts of ${course.title}"),
                    sortOrder = 1L,
                    published = true,
                    requireAllSubmodules = true,
                    completionRuleSummary = "Complete all published submodules"
                )
            )
        }

        val grouped = linkedMapOf<String, MutableList<CourseLesson>>()
        lessons.sortedBy { it.orderIndex }.forEach { lesson ->
            val key = lesson.sectionTitle.ifBlank { "Module 1: Core Curriculum" }
            grouped.getOrPut(key) { mutableListOf() }.add(lesson)
        }

        return grouped.entries.mapIndexed { idx, (sectionTitle, sectionLessons) ->
            CourseModule(
                id = "mod_${course.id}_${idx + 1}",
                courseId = course.id,
                title = sectionTitle,
                description = "Covers ${sectionLessons.joinToString(", ") { it.title }}",
                learningObjectives = sectionLessons.map { "Master ${it.title}" },
                sortOrder = (idx + 1).toLong(),
                published = true,
                requireAllSubmodules = true,
                requiredSubmoduleIds = sectionLessons.map { "sub_${it.id}" },
                requireAssessmentPass = false,
                minAssessmentScore = 70L,
                completionRuleSummary = "Complete all ${sectionLessons.size} submodule(s)"
            )
        }
    }

    fun defaultSubmodulesForCourse(
        course: Course,
        lessons: List<CourseLesson>
    ): List<CourseSubmodule> {
        if (course.id == "course_embedded_arduino") {
            return embeddedSystemsDefaultSubmodules(lessons)
        }
        val modules = defaultModulesForCourse(course, lessons)
        val moduleIdByTitle = modules.associate { it.title to it.id }

        return lessons.sortedBy { it.orderIndex }.mapIndexed { idx, lesson ->
            val modId = moduleIdByTitle[lesson.sectionTitle.ifBlank { "Module 1: Core Curriculum" }]
                ?: modules.first().id
            CourseSubmodule(
                id = "sub_${lesson.id}",
                courseId = course.id,
                moduleId = modId,
                title = lesson.title,
                description = "Structured study notes, video lesson, and practice for ${lesson.title}.",
                learningObjectives = extractObjectivesFromMarkdown(lesson.bodyMarkdown, lesson.title),
                estimatedMinutes = lesson.durationMinutes.coerceAtLeast(10L),
                sortOrder = (idx + 1).toLong(),
                published = lesson.published,
                keyLearningPoints = extractKeyPoints(lesson.bodyMarkdown),
                practiceExercises = listOf(
                    "Review the study notes and write a concise summary of ${lesson.title} in your own words.",
                    "Inspect the practical example snippet and trace each step carefully."
                ),
                studyNotesMarkdown = lesson.bodyMarkdown,
                codeSnippet = lesson.codeSnippet,
                legacyLessonId = lesson.id,
                videoReviewStatus = VideoReviewStatus.NONE.name,
                requiredForModuleCompletion = true
            )
        }
    }

    private fun embeddedSystemsDefaultModules(): List<CourseModule> = listOf(
        CourseModule(
            id = "mod_emb_1",
            courseId = "course_embedded_arduino",
            title = "Module 1: Introduction to Embedded Systems",
            description = "Architecture of embedded devices, real-time constraints, voltage/current basics, and digital logic gates.",
            learningObjectives = listOf(
                "Distinguish general-purpose computing from dedicated embedded controllers",
                "Apply Ohm's Law and combinational logic gates in hardware design"
            ),
            sortOrder = 1L,
            published = true,
            requireAllSubmodules = true,
            requiredSubmoduleIds = listOf("sub_les_eng_1"),
            completionRuleSummary = "Complete all published submodules in Module 1"
        ),
        CourseModule(
            id = "mod_emb_2",
            courseId = "course_embedded_arduino",
            title = "Module 2: Microcontrollers and Microprocessors",
            description = "Compare MCUs vs MPUs, Harvard vs Von Neumann memory buses, clock cycles, and flash/SRAM architecture.",
            learningObjectives = listOf(
                "Compare MCU integrated peripherals with MPU external buses",
                "Identify GPIO, ADC, PWM, and timer blocks on an ATmega328P MCU"
            ),
            sortOrder = 2L,
            published = true,
            requireAllSubmodules = true,
            requiredSubmoduleIds = listOf("sub_emb_2_1"),
            completionRuleSummary = "Complete all published submodules in Module 2"
        ),
        CourseModule(
            id = "mod_emb_3",
            courseId = "course_embedded_arduino",
            title = "Module 3: Arduino Programming",
            description = "Step-by-step Arduino Uno firmware engineering from IDE setup through digital and analog I/O projects.",
            learningObjectives = listOf(
                "Configure the Arduino Uno board and Arduino IDE cleanly",
                "Write deterministic setup()/loop() firmware using digital and analog I/O"
            ),
            sortOrder = 3L,
            published = true,
            requireAllSubmodules = true,
            requiredSubmoduleIds = listOf(
                "sub_emb_3_1", "sub_emb_3_2", "sub_emb_3_3", "sub_emb_3_4",
                "sub_emb_3_5", "sub_emb_3_6", "sub_emb_3_7", "sub_emb_3_8"
            ),
            completionRuleSummary = "Complete Submodules 3.1 through 3.8"
        ),
        CourseModule(
            id = "mod_emb_4",
            courseId = "course_embedded_arduino",
            title = "Module 4: Electronic Components and Circuit Design",
            description = "Resistors, capacitors, diodes, transistors, breadboard layout, and multimeter fault isolation.",
            learningObjectives = listOf(
                "Verify ATX and DC power rails within tolerance using a digital multimeter",
                "Practice ESD safety and solderless breadboard prototyping"
            ),
            sortOrder = 4L,
            published = true,
            requireAllSubmodules = true,
            requiredSubmoduleIds = listOf("sub_les_eng_3"),
            completionRuleSummary = "Complete all published submodules in Module 4"
        ),
        CourseModule(
            id = "mod_emb_5",
            courseId = "course_embedded_arduino",
            title = "Module 5: Sensors and Actuators",
            description = "Interfacing ultrasonic, temperature, and LDR sensors with PWM servo motors, relays, and LCD displays.",
            learningObjectives = listOf(
                "Calibrate analog and digital sensor readings safely",
                "Drive actuators using PWM signals and flyback protection diodes"
            ),
            sortOrder = 5L,
            published = true,
            requireAllSubmodules = true,
            requiredSubmoduleIds = listOf("sub_emb_5_1"),
            completionRuleSummary = "Complete all published submodules in Module 5"
        ),
        CourseModule(
            id = "mod_emb_6",
            courseId = "course_embedded_arduino",
            title = "Module 6: Hardware Engineering Projects",
            description = "Capstone embedded prototypes integrating sensor telemetry, threshold alerts, and serial diagnostics.",
            learningObjectives = listOf(
                "Assemble an end-to-end automated embedded controller project",
                "Document wiring diagrams, firmware flow, and verification tests"
            ),
            sortOrder = 6L,
            published = true,
            requireAllSubmodules = true,
            requiredSubmoduleIds = listOf("sub_emb_6_1"),
            completionRuleSummary = "Complete all published submodules in Module 6"
        )
    )

    private fun embeddedSystemsDefaultSubmodules(legacyLessons: List<CourseLesson>): List<CourseSubmodule> {
        val les1 = legacyLessons.firstOrNull { it.id == "les_eng_1" }
        val les2 = legacyLessons.firstOrNull { it.id == "les_eng_2" }
        val les3 = legacyLessons.firstOrNull { it.id == "les_eng_3" }

        return listOf(
            CourseSubmodule(
                id = "sub_les_eng_1",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_1",
                title = "Submodule 1.1: Voltage, Current, Resistors & Digital Logic Gates",
                description = "Foundational electronics math, Ohm's Law LED current limiting, and digital logic truth tables.",
                learningObjectives = listOf("Calculate protective resistor values using Ohm's Law", "Evaluate AND, OR, and XOR gate outputs"),
                estimatedMinutes = 25L,
                sortOrder = 1L,
                published = true,
                keyLearningPoints = listOf("V = I x R governs DC circuits", "Use standard 220 Ohm resistor for 5V LED protection", "XOR outputs HIGH when inputs differ"),
                practiceExercises = listOf("Compute the resistor value required for a 2.0V LED at 15mA from a 5.0V supply."),
                studyNotesMarkdown = les1?.bodyMarkdown.orEmpty(),
                codeSnippet = les1?.codeSnippet.orEmpty(),
                legacyLessonId = "les_eng_1"
            ),
            CourseSubmodule(
                id = "sub_emb_2_1",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_2",
                title = "Submodule 2.1: Microcontrollers (MCU) vs Microprocessors (MPU)",
                description = "Understand on-chip Flash, SRAM, EEPROM, clock oscillators, and integrated I/O peripherals.",
                learningObjectives = listOf("Differentiate an ATmega328P MCU from an x86/ARM desktop MPU", "Trace memory map roles of Flash vs SRAM"),
                estimatedMinutes = 20L,
                sortOrder = 1L,
                published = true,
                keyLearningPoints = listOf("MCUs integrate CPU, Flash, SRAM, timers, and ADC on one silicon die", "Flash stores firmware non-volatile; SRAM holds runtime variables"),
                practiceExercises = listOf("List three embedded appliances best suited for an 8-bit MCU rather than a full Linux MPU."),
                studyNotesMarkdown = "1. MCU Architecture\nMicrocontrollers combine a CPU core, non-volatile Flash program memory, volatile SRAM, timers, ADC, and GPIO pins on a single chip.\n\n2. MPU Comparison\nMicroprocessors rely on external RAM/storage chips for high-throughput OS workloads, whereas MCUs excel at deterministic low-power hardware control.",
                codeSnippet = "ATmega328P Specs:\n- Flash: 32 KB (firmware)\n- SRAM: 2 KB (runtime variables)\n- EEPROM: 1 KB (persistent settings)\n- Clock: 16 MHz crystal"
            ),
            CourseSubmodule(
                id = "sub_emb_3_1",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.1: Introduction to Arduino",
                description = "Overview of the open-source Arduino hardware ecosystem, shields, and real-world prototyping.",
                learningObjectives = listOf("Explain why Arduino accelerates hardware prototyping"),
                estimatedMinutes = 15L,
                sortOrder = 1L,
                published = true,
                keyLearningPoints = listOf("Open-source hardware + C/C++ Wiring API", "Bootloader allows USB flashing without external programmers"),
                practiceExercises = listOf("Identify two advantages of using an Arduino bootloader over bare-metal ISP flashing."),
                studyNotesMarkdown = "Arduino pairs standardized microcontroller boards with a beginner-friendly C++ library layer and USB serial bootloader so engineers can rapidly prototype sensors and actuators."
            ),
            CourseSubmodule(
                id = "sub_emb_3_2",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.2: Understanding the Arduino Uno Board",
                description = "Pinout walkthrough: 14 digital GPIO pins, 6 PWM (~) pins, A0–A5 analog inputs, 5V/3.3V rails, and USB-UART bridge.",
                learningObjectives = listOf("Locate power rails, digital pins 0–13, PWM pins, and analog pins A0–A5"),
                estimatedMinutes = 20L,
                sortOrder = 2L,
                published = true,
                keyLearningPoints = listOf("Pins 3, 5, 6, 9, 10, 11 support 8-bit PWM (~)", "Pins A0–A5 read 10-bit analog voltages (0–1023)", "Never draw more than 40mA from a single Uno GPIO pin"),
                practiceExercises = listOf("List all six PWM-capable digital pins on an Arduino Uno R3."),
                studyNotesMarkdown = "The Arduino Uno R3 uses the ATmega328P operating at 5V logic. Digital pins 0 and 1 handle hardware UART TX/RX serial, pins 3/5/6/9/10/11 provide PWM output, and pins A0–A5 feed a 10-bit ADC."
            ),
            CourseSubmodule(
                id = "sub_emb_3_3",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.3: Arduino IDE Installation and Setup",
                description = "Installing Arduino IDE 2.x, selecting Board & COM/ttyUSB port, and verifying compilation with Blink.",
                learningObjectives = listOf("Configure board target, USB serial port, and Serial Monitor baud rate"),
                estimatedMinutes = 15L,
                sortOrder = 3L,
                published = true,
                keyLearningPoints = listOf("Verify (Compile) checks syntax before uploading", "Serial.begin(9600) must match Serial Monitor baud rate"),
                practiceExercises = listOf("Verify why mismatched baud rates produce garbled characters in Serial Monitor."),
                studyNotesMarkdown = "Install Arduino IDE, connect the Uno via USB-B cable, pick Tools -> Board -> Arduino Uno, choose the active COM/USB port, and match Serial Monitor baud rate to 9600 bps."
            ),
            CourseSubmodule(
                id = "sub_emb_3_4",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.4: Understanding Arduino Programming Structure",
                description = "Lifecycle of void setup() vs void loop(), preprocessor #define directives, and non-blocking timing basics.",
                learningObjectives = listOf("Explain when setup() and loop() run on microcontroller power-up"),
                estimatedMinutes = 20L,
                sortOrder = 4L,
                published = true,
                keyLearningPoints = listOf("setup() executes once after reset", "loop() repeats continuously while powered"),
                practiceExercises = listOf("Rewrite a pin initialization inside setup() instead of repeating it in loop()."),
                studyNotesMarkdown = "Every Arduino sketch defines two mandatory entry functions: void setup() for one-time pin and serial initialization, and void loop() for continuous execution.",
                codeSnippet = "void setup() {\n  Serial.begin(9600);\n  pinMode(13, OUTPUT);\n}\nvoid loop() {\n  digitalWrite(13, HIGH);\n  delay(500);\n}"
            ),
            CourseSubmodule(
                id = "sub_emb_3_5",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.5: Variables and Data Types",
                description = "Choosing memory-efficient int, unsigned long, float, bool, const int, and byte on 2 KB SRAM.",
                learningObjectives = listOf("Select appropriate data types to avoid integer overflow and SRAM exhaustion"),
                estimatedMinutes = 20L,
                sortOrder = 5L,
                published = true,
                keyLearningPoints = listOf("int holds -32,768 to 32,767 on Uno (16-bit)", "Use unsigned long for millis() timestamps", "const int prevents accidental pin reassignment"),
                practiceExercises = listOf("Identify why millis() must be stored in unsigned long instead of int."),
                studyNotesMarkdown = "Because the ATmega328P provides only 2 KB of SRAM, choosing byte (8-bit) for small pin numbers and unsigned long (32-bit) for millis() timers prevents memory waste and overflow.",
                codeSnippet = "const byte LED_PIN = 13;\nunsigned long lastTickMs = 0;\nbool systemArmed = true;"
            ),
            CourseSubmodule(
                id = "sub_emb_3_6",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.6: Digital Input and Output",
                description = "Using pinMode(), digitalWrite(), digitalRead(), and internal INPUT_PULLUP resistors cleanly.",
                learningObjectives = listOf("Read push-buttons reliably without floating pin noise using INPUT_PULLUP"),
                estimatedMinutes = 25L,
                sortOrder = 6L,
                published = true,
                keyLearningPoints = listOf("INPUT_PULLUP enables ~20k–50k internal resistor to 5V", "Pressed button connected to GND reads LOW when using INPUT_PULLUP"),
                practiceExercises = listOf("Explain what causes a floating digital input pin when no pull resistor is used."),
                studyNotesMarkdown = les2?.bodyMarkdown ?: "Configure digital I/O with pinMode(). Use INPUT_PULLUP for switches wired to ground so inputs never float.",
                codeSnippet = "pinMode(2, INPUT_PULLUP);\npinMode(13, OUTPUT);\nif (digitalRead(2) == LOW) digitalWrite(13, HIGH);",
                legacyLessonId = "les_eng_2"
            ),
            CourseSubmodule(
                id = "sub_emb_3_7",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.7: Analog Input and Output",
                description = "10-bit ADC readings via analogRead(A0) (0–1023) and 8-bit PWM duty cycle output via analogWrite(pin, 0–255).",
                learningObjectives = listOf("Map 0–1023 sensor values to 0–255 PWM brightness using map()"),
                estimatedMinutes = 25L,
                sortOrder = 7L,
                published = true,
                keyLearningPoints = listOf("analogRead returns 0–1023 (10-bit resolution)", "analogWrite outputs 0–255 PWM duty cycle (~490/980 Hz)"),
                practiceExercises = listOf("Calculate the expected analogRead value for 2.5V on a 5.0V reference."),
                studyNotesMarkdown = "Arduino Uno measures 0–5V analog voltages through a 10-bit ADC (0–1023 steps) and modulates output power using 8-bit PWM (0–255).",
                codeSnippet = "int raw = analogRead(A0);\nint pwm = map(raw, 0, 1023, 0, 255);\nanalogWrite(9, pwm);"
            ),
            CourseSubmodule(
                id = "sub_emb_3_8",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_3",
                title = "Submodule 3.8: Practical Arduino Projects",
                description = "Integrating temperature/light sensing, hysteresis control, status LEDs, and Serial telemetry.",
                learningObjectives = listOf("Design a complete threshold-controlled smart lighting & thermal alert sketch"),
                estimatedMinutes = 30L,
                sortOrder = 8L,
                published = true,
                keyLearningPoints = listOf("Add hysteresis deadband to stop relay chatter", "Log calibrated engineering units over Serial"),
                practiceExercises = listOf("Write pseudocode for an automatic streetlamp controller with LDR threshold hysteresis."),
                studyNotesMarkdown = "Combine sensor sampling, threshold hysteresis, PWM dimming, and Serial telemetry into a reliable embedded controller project.",
                codeSnippet = "if (lightLevel < 350) analogWrite(9, 220);\nelse if (lightLevel > 420) analogWrite(9, 0);"
            ),
            CourseSubmodule(
                id = "sub_les_eng_3",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_4",
                title = "Submodule 4.1: PC Hardware Maintenance & Multimeter Fault Isolation",
                description = "ESD protection, measuring +12V/+5V/+3.3V ATX rails within ±5%, and diagnosing No-POST faults.",
                learningObjectives = listOf("Verify ATX DC rails safely using a digital multimeter"),
                estimatedMinutes = 25L,
                sortOrder = 1L,
                published = true,
                keyLearningPoints = listOf("Always wear a grounded ESD wrist strap", "ATX PSU rails must stay within ±5% nominal voltage"),
                practiceExercises = listOf("State the valid ±5% voltage window for a +12V ATX rail."),
                studyNotesMarkdown = les3?.bodyMarkdown.orEmpty(),
                codeSnippet = les3?.codeSnippet.orEmpty(),
                legacyLessonId = "les_eng_3"
            ),
            CourseSubmodule(
                id = "sub_emb_5_1",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_5",
                title = "Submodule 5.1: Interfacing Sensors & Actuators Safely",
                description = "Ultrasonic echo timing, DHT temperature reading, NPN transistor drivers, and flyback diodes for inductive loads.",
                learningObjectives = listOf("Protect microcontroller pins from inductive back-EMF using flyback diodes"),
                estimatedMinutes = 25L,
                sortOrder = 1L,
                published = true,
                keyLearningPoints = listOf("Inductive relays/motors require a 1N4007 flyback diode", "Use transistor/MOSFET drivers for loads > 40mA"),
                practiceExercises = listOf("Explain why a DC motor should never be powered directly from an Arduino digital pin."),
                studyNotesMarkdown = "Sensors convert physical phenomena into electrical signals while actuators require dedicated current amplification and flyback diodes to prevent microcontroller damage."
            ),
            CourseSubmodule(
                id = "sub_emb_6_1",
                courseId = "course_embedded_arduino",
                moduleId = "mod_emb_6",
                title = "Submodule 6.1: Capstone Automated Hardware System",
                description = "End-to-end engineering checklist: power budget, schematic review, modular firmware, and acceptance test log.",
                learningObjectives = listOf("Validate an integrated multi-sensor embedded build against acceptance criteria"),
                estimatedMinutes = 30L,
                sortOrder = 1L,
                published = true,
                keyLearningPoints = listOf("Verify common ground (GND) across all sensor modules", "Measure idle vs peak current draw before field deployment"),
                practiceExercises = listOf("Draft an acceptance test checklist for a smart greenhouse controller."),
                studyNotesMarkdown = "A complete embedded hardware project connects power regulation, clean common-ground wiring, modular firmware drivers, and documented fault-recovery tests."
            )
        )
    }

    private fun extractObjectivesFromMarkdown(markdown: String, fallbackTitle: String): List<String> {
        val lines = markdown.lines()
            .map { it.trim() }
            .filter { it.matches(Regex("^\\d+\\..*")) }
            .map { it.replaceFirst(Regex("^\\d+\\.\\s*"), "") }
            .take(3)
        return if (lines.isNotEmpty()) lines else listOf("Understand and apply $fallbackTitle")
    }

    private fun extractKeyPoints(markdown: String): List<String> {
        val bullets = markdown.lines()
            .map { it.trim() }
            .filter { it.startsWith("•") || it.startsWith("- ") || it.startsWith("Key Exam Takeaway:") }
            .map { it.removePrefix("•").removePrefix("-").trim() }
            .filter { it.length > 8 }
            .take(4)
        return if (bullets.isNotEmpty()) bullets else listOf("Review core definitions and worked examples in this submodule.")
    }
}
