package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Question::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun questionDao(): QuestionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "quest_learning_database"
                )
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(private val scope: CoroutineScope) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // 数据库首次创建时，可异步预填充基础题库
                INSTANCE?.let { database ->
                    scope.launch {
                        populateDatabase(database.questionDao())
                    }
                }
            }
        }

        suspend fun populateDatabase(dao: QuestionDao) {
            if (dao.getQuestionCount() == 0) {
                val seedQuestions = listOf(
                    Question(
                        id = "DB_G1_CHI_1",
                        content = "古诗《咏鹅》中，“曲项向天歌”下一句是？",
                        correctAnswer = "白毛浮绿水",
                        distractors = listOf("红掌拨清波", "黄莺鸣翠柳", "春风吹又生"),
                        difficulty = DifficultyLevel.EASY,
                        subject = com.example.model.Subject.CHINESE,
                        grade = 1,
                        levelNumber = 1,
                        title = "古诗名句填空",
                        textbookSource = "部编版语文一年级上册·课文《咏鹅》",
                        hintKnowledge = "唐代骆宾王七岁时所作，描写白鹅在水中伸长脖子歌唱嬉戏。",
                        hintClue = "鹅身上的羽毛是白色的，浮在绿水上。",
                        detailedSolution = "全诗为：“鹅，鹅，鹅，曲项向天歌。白毛浮绿水，红掌拨清波。”"
                    ),
                    Question(
                        id = "DB_G1_MAT_1",
                        content = "计算算式：8 + 7 = ？",
                        correctAnswer = "15",
                        distractors = listOf("13", "14", "16"),
                        difficulty = DifficultyLevel.EASY,
                        subject = com.example.model.Subject.MATH,
                        grade = 1,
                        levelNumber = 1,
                        title = "20以内进位加法",
                        textbookSource = "人教版数学一年级上册·第八单元",
                        hintKnowledge = "利用“凑十法”：把7分成2和5，8加2凑成10，再加5。",
                        hintClue = "8 + 2 = 10，还剩下5。",
                        detailedSolution = "8 + 7 = 8 + 2 + 5 = 10 + 5 = 15。"
                    ),
                    Question(
                        id = "DB_G1_ENG_1",
                        content = "在早晨上学遇见老师时，用英语应该怎样礼貌打招呼？",
                        correctAnswer = "Good morning!",
                        distractors = listOf("Good night!", "Goodbye!", "Thank you!"),
                        difficulty = DifficultyLevel.EASY,
                        subject = com.example.model.Subject.ENGLISH,
                        grade = 1,
                        levelNumber = 1,
                        title = "日常问候语",
                        textbookSource = "人教PEP版英语一年级·Unit 1 Hello!",
                        hintKnowledge = "Morning表示早晨，Night表示夜晚。",
                        hintClue = "早晨见面问好。",
                        detailedSolution = "早晨问好使用“Good morning!”（早上好！）。"
                    ),
                    Question(
                        id = "DB_G5_CHI_1",
                        content = "“王师北定中原日，家祭无忘告乃翁”表达了诗人陆游怎样的心愿？",
                        correctAnswer = "渴望祖国统一的强烈爱国之情",
                        distractors = listOf("希望家人富贵安康", "期待朝廷封赏官职", "喜爱游山玩水"),
                        difficulty = DifficultyLevel.MEDIUM,
                        subject = com.example.model.Subject.CHINESE,
                        grade = 5,
                        levelNumber = 1,
                        title = "爱国诗篇名句",
                        textbookSource = "部编版语文五年级上册·古诗三首《示儿》",
                        hintKnowledge = "陆游临终前嘱咐儿子：等朝廷军队收复失地的那天，祭祀千万别忘了告诉父亲。",
                        hintClue = "围绕“北定中原”与“九州同”，反映爱国心愿。",
                        detailedSolution = "这首诗是陆游的绝笔，饱含抗金收复失地、国家重归统一的渴望。"
                    ),
                    Question(
                        id = "DB_G6_MAT_1",
                        content = "已知一个圆的半径 r = 2 厘米，若圆周率 π 取 3.14，它的面积是多少平方厘米？",
                        correctAnswer = "12.56",
                        distractors = listOf("6.28", "18.84", "25.12"),
                        difficulty = DifficultyLevel.HARD,
                        subject = com.example.model.Subject.MATH,
                        grade = 6,
                        levelNumber = 1,
                        title = "圆的面积计算",
                        textbookSource = "人教版数学六年级上册·第五单元《圆》",
                        hintKnowledge = "圆的面积公式：S = πr²。",
                        hintClue = "半径平方是 2 × 2 = 4，再乘以 3.14。",
                        detailedSolution = "S = 3.14 × (2 × 2) = 12.56平方厘米。"
                    )
                )
                dao.insertQuestions(seedQuestions)
            }
        }
    }
}
