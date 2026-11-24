package com.example.blossom

data class Lesson(val id: Long, val title: String, val category: String, val body: String,
    val source: String, val url: String, val question: String, val answers: List<String>,
    val correct: Int, val explanation: String, val bookmarked: Boolean = false, val completed: Boolean = false)

object LessonLibrary {
    const val reviewed = "2026-11-21"
    val lessons = listOf(
        Lesson(1, "Meet your menstrual cycle", "Cycle basics",
            "A period is the shedding of the uterus lining. Hormone changes coordinate the menstrual cycle; ovulation means an ovary releases an egg. These processes are related, but bleeding dates alone cannot confirm ovulation.\n\nUse your records to describe your own experiences. Blossom does not determine fertile days or provide contraception advice.",
            "Office on Women’s Health · Your menstrual cycle", "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
            "What does ovulation mean?", listOf("An ovary releases an egg", "A period always begins", "A diary entry is saved"), 0,
            "Ovulation is the release of an egg from an ovary. Period dates alone do not establish when it occurred."),
        Lesson(2, "Counting a cycle", "Cycle basics",
            "Cycle day 1 is the first day of a period. A cycle continues until the day before the next period begins. Cycle length is the number of days between those two start dates.\n\nFor example, starts on October 1 and October 29 are 28 days apart. Period duration counts bleeding days instead; it is a different measurement.",
            "NHS · Irregular periods", "https://www.nhs.uk/symptoms/irregular-periods/",
            "Which dates are used to count cycle length?", listOf("The first and last bleeding days", "Two consecutive period start dates", "Two unrelated check-ins"), 1,
            "Cycle length measures the interval between consecutive period starts, rather than the number of bleeding days."),
        Lesson(3, "Make your diary useful", "Self-awareness",
            "A diary can include when bleeding starts, how long it lasts, flow, symptoms, and whether experiences interrupt school or work. Notes can help you describe changes at a healthcare visit.\n\nYou do not need to remember everything at once. Enter what you know, and edit mistakes later. An app summary describes entered records; it is not a diagnosis.",
            "Office on Women’s Health · Your menstrual cycle", "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
            "What is a useful reason to keep a menstrual diary?", listOf("To diagnose a condition automatically", "To guarantee a future period date", "To describe experiences to a health professional"), 2,
            "Records can support a conversation with a health professional; they cannot establish a diagnosis."),
        Lesson(4, "Moods and premenstrual symptoms", "Symptoms",
            "Premenstrual syndrome (PMS) describes symptoms that can occur before a period. Experiences can include mood changes, headaches, tiredness, and bloating. Symptoms differ between people and can change from month to month.\n\nRecord timing and impact rather than assuming every mood change is hormonal. If symptoms disrupt daily life, discuss them with a healthcare professional.",
            "NHS · PMS", "https://www.nhs.uk/conditions/pre-menstrual-syndrome/",
            "Does everyone experience the same PMS symptoms?", listOf("Yes, in a fixed pattern", "No, symptoms can differ", "Only an app can tell"), 1,
            "PMS experiences vary between individuals and across months."),
        Lesson(5, "Understanding period pain", "Symptoms",
            "Period cramps can occur around the start of bleeding and may involve the lower abdomen, back, or thighs. Pain may happen as the uterus contracts.\n\nWarmth and gentle activity may help some people. Ask a healthcare professional about pain that interferes with usual activities. Seek urgent medical advice for severe or worsening pelvic pain, particularly when usual pain relief has not helped. This lesson does not prescribe medicines.",
            "NHS · Period pain", "https://www.nhs.uk/symptoms/period-pain/",
            "What should you do about pain that stops usual activities?", listOf("Ignore it because all pain is harmless", "Rely on the flower to diagnose it", "Discuss it with a healthcare professional"), 2,
            "Pain affecting daily activities deserves professional attention. Severe or worsening pain may need urgent assessment."),
        Lesson(6, "Products and personal care", "Everyday care",
            "Period products have different instructions and capacities. Choose a suitable product and follow its directions for use, changing, and cleaning. Change a product before it becomes full or soaked.\n\nMenstrual care also involves access to information, privacy, and appropriate facilities. Needing supplies or support is not something to be ashamed of.",
            "Office on Women’s Health · Product care; UNICEF · Menstrual health and hygiene", "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
            "Which approach is appropriate when using a period product?", listOf("Follow the product’s instructions", "Use one schedule for every product", "Wait until it leaks every time"), 0,
            "Instructions vary by product. Follow its directions rather than assuming all products have the same use or cleaning schedule."),
        Lesson(7, "When to ask for support", "Getting support",
            "Speak with a healthcare professional when bleeding or other period concerns affect your daily life. A record of symptoms and product changes can help explain what is happening.\n\nHeavy bleeding may involve frequent product changes or needing multiple products together. Seek help rather than using an app to decide the cause. Blossom cannot rule out a medical problem.",
            "NHS · Period problems", "https://www.nhs.uk/conditions/periods/period-problems/",
            "Can a tracking app rule out a medical problem?", listOf("Yes, if there are enough entries", "No, professional assessment may be needed", "Yes, if a cycle average appears"), 1,
            "A tracker helps organize information; it does not replace professional assessment."),
        Lesson(8, "Your body deserves understanding", "Getting support",
            "Menstrual health includes physical, mental, and social well-being. Accurate information, appropriate care, and the ability to participate in daily life all matter.\n\nMenstruation should not be a reason for shame or exclusion. Learning about the body can support informed questions and respectful conversations. Blossom’s flower celebrates learning, not a judgement about your cycle.",
            "World Health Organization · Menstrual health", "https://www.who.int/news-room/fact-sheets/detail/menstrual-health",
            "What does Blossom’s learning flower represent?", listOf("A medical diagnosis", "Whether cycles are healthy", "Completed learning checks"), 2,
            "The flower represents learning progress. It is never a health score.")
    )
}
