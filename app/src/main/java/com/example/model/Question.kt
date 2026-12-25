package com.example.model

enum class Subject(val displayName: String, val iconEmoji: String, val colorHex: Long) {
    CHINESE("语文", "📖", 0xFFFF7043),
    MATH("数学", "📐", 0xFF29B6F6),
    ENGLISH("英语", "🔤", 0xFF66BB6A)
}

enum class Grade(
    val gradeNumber: Int,
    val displayName: String,
    val slogan: String,
    val shortLabel: String = "${gradeNumber}年"
) {
    KINDERGARTEN(0, "幼儿园", "萌芽启蒙 · 认字数数", "幼儿"),
    GRADE_1(1, "一年级", "快乐启蒙 · 探索新知", "1年"),
    GRADE_2(2, "二年级", "字词筑基 · 趣味计算", "2年"),
    GRADE_3(3, "三年级", "阅读积累 · 乘除几何", "3年"),
    GRADE_4(4, "四年级", "成语诗词 · 逻辑推理", "4年"),
    GRADE_5(5, "五年级", "名篇品读 · 简易方程", "5年"),
    GRADE_6(6, "六年级", "文言小品 · 综合冲刺", "6年");

    companion object {
        fun fromNumber(gradeNumber: Int): Grade =
            entries.find { it.gradeNumber == gradeNumber } ?: GRADE_1
    }
}

data class Question(
    val id: String,
    val grade: Int = 1,
    val subject: Subject = Subject.CHINESE,
    val levelNumber: Int = 1,
    val title: String = "",
    val textbookSource: String = "",
    val questionText: String,
    val options: List<String>,
    val correctOptionIndex: Int = 0,
    val isMultipleChoice: Boolean = false,
    val correctOptionIndices: List<Int> = listOf(correctOptionIndex),
    // 3 progressive hints for the new feature
    val hint1Knowledge: String = "",
    val hint2Clue: String = "",
    val eliminatedOptionIndices: List<Int> = emptyList(),
    val hint3DetailedSolution: String = ""
) {
    /**
     * 判断学生选中的选项集合是否完全正确
     */
    fun isAnswerCorrect(selectedIndices: Set<Int>): Boolean {
        return if (isMultipleChoice) {
            selectedIndices.isNotEmpty() && selectedIndices == correctOptionIndices.toSet()
        } else {
            selectedIndices.size == 1 && selectedIndices.contains(correctOptionIndex)
        }
    }
}

