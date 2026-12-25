package com.example.data

import com.example.data.questions.ChineseQuestionBank
import com.example.data.questions.EnglishQuestionBank
import com.example.data.questions.KindergartenQuestionBank
import com.example.data.questions.MathQuestionBank
import com.example.model.Grade
import com.example.model.Question
import com.example.model.StageInfo
import com.example.model.Subject

object QuestionRepository {

    fun getStagesForGradeAndSubject(grade: Int, subject: Subject): List<StageInfo> {
        val stageTitles = if (grade == 0) {
            when (subject) {
                Subject.CHINESE -> listOf("动物儿歌乐园", "颜色常识花园", "启蒙识字小屋", "礼貌童谣岛", "生活百科小星")
                Subject.MATH -> listOf("数数果园乐", "比大小多少", "积木图形屋", "5以内加减乐", "10以内规律岛")
                Subject.ENGLISH -> listOf("ABC字母岛", "可爱动物园", "彩虹颜色屋", "水果数字铺", "礼貌问候星")
            }
        } else {
            when (subject) {
                Subject.CHINESE -> listOf("拼音字词森林", "经典诗文书院", "成语典故秘境", "课文博览殿堂", "状元冲关之巅")
                Subject.MATH -> listOf("口算数字乐园", "图形几何城堡", "趣味应用工坊", "逻辑推理迷宫", "奥数小霸王台")
                Subject.ENGLISH -> listOf("字母单词萌芽岛", "奇妙动物王国", "校园生活天地", "日常情景交际", "口语挑战之星")
            }
        }

        val desc = if (grade == 0) {
            "专为学龄前小朋友设计的趣味启蒙${subject.displayName}互动小游戏"
        } else {
            "涵盖${Grade.fromNumber(grade).displayName}部编版${subject.displayName}核心知识点"
        }

        return (1..5).map { levelNum ->
            StageInfo(
                grade = grade,
                subject = subject,
                levelNumber = levelNum,
                title = "第${levelNum}关：${stageTitles[levelNum - 1]}",
                description = desc,
                isUnlocked = levelNum == 1, // Default level 1 unlocked
                stars = 0
            )
        }
    }

    fun getQuestions(grade: Int, subject: Subject, levelNumber: Int): List<Question> {
        val all = combinedQuestions.filter { it.grade == grade && it.subject == subject && it.levelNumber == levelNumber }
        if (all.isNotEmpty()) return all

        // If specific level doesn't have exact match, fallback to general questions for that grade & subject
        val fallback = combinedQuestions.filter { it.grade == grade && it.subject == subject }
        if (fallback.isNotEmpty()) return fallback.take(5)

        // General fallback
        return combinedQuestions.filter { it.subject == subject }.take(5)
    }

    fun findQuestionById(id: String): Question? {
        return combinedQuestions.find { it.id == id }
    }

    fun getAllQuestions(): List<Question> = combinedQuestions

    fun getDailyChallengeQuestions(grade: Int, dateStr: String): List<Question> {
        val seed = (dateStr.hashCode() + grade * 7919).toLong()
        val rng = kotlin.random.Random(seed)

        fun pickTwoForSubject(subject: Subject): List<Question> {
            val gradeMatches = combinedQuestions.filter { it.grade == grade && it.subject == subject }
            val pool = if (gradeMatches.size >= 2) {
                gradeMatches
            } else {
                val others = combinedQuestions.filter { it.subject == subject && it.grade != grade }
                gradeMatches + others
            }
            return pool.shuffled(rng).distinctBy { it.id }.take(2)
        }

        val chinese = pickTwoForSubject(Subject.CHINESE)
        val math = pickTwoForSubject(Subject.MATH)
        val english = pickTwoForSubject(Subject.ENGLISH)

        return chinese + math + english
    }

    private val combinedQuestions: List<Question> by lazy {
        KindergartenQuestionBank.questions + ChineseQuestionBank.questions + MathQuestionBank.questions + EnglishQuestionBank.questions
    }
}
