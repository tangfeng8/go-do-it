package com.kidsenglish.app

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KidsEnglishApp()
        }
    }
}

enum class Screen {
    HOME, VIDEOS, PHRASES, READING, RECORD
}

@Composable
fun KidsEnglishApp() {
    val context = LocalContext.current
    val tts = remember { TtsHelper(context) }

    DisposableEffect(Unit) {
        onDispose { tts.shutdown() }
    }

    var screen by remember { mutableStateOf(Screen.HOME) }

    MaterialTheme {
        when (screen) {
            Screen.HOME -> HomeScreen { screen = it }
            Screen.VIDEOS -> PlaceholderScreen(
                title = "看动画",
                body = "第一版先保留动画入口。后续把有授权的 mp4 放到 res/raw，再接入 ExoPlayer 播放器。",
                onBack = { screen = Screen.HOME }
            )
            Screen.PHRASES -> PhraseScreen(tts) { screen = Screen.HOME }
            Screen.READING -> ReadingScreen(tts) { screen = Screen.HOME }
            Screen.RECORD -> PlaceholderScreen(
                title = "跟读练习",
                body = "第一版先练听音跟读。录音权限和发音评分下一版接入。",
                onBack = { screen = Screen.HOME }
            )
        }
    }
}

@Composable
private fun HomeScreen(onNavigate: (Screen) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("儿童英语乐园", fontSize = 30.sp)
        Text("人教版 PEP · 三年级上册", fontSize = 16.sp)

        Spacer(Modifier.height(16.dp))

        HomeButton("🎬 看动画") { onNavigate(Screen.VIDEOS) }
        HomeButton("💬 日常用语") { onNavigate(Screen.PHRASES) }
        HomeButton("📖 课本点读") { onNavigate(Screen.READING) }
        HomeButton("🎤 跟读练习") { onNavigate(Screen.RECORD) }
    }
}

@Composable
private fun HomeButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Text(text, fontSize = 24.sp)
    }
}

@Composable
private fun PlaceholderScreen(
    title: String,
    body: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Button(onClick = onBack) { Text("← 返回首页") }
        Text(title, fontSize = 30.sp)
        Text(body, fontSize = 18.sp)
    }
}

@Composable
private fun PhraseScreen(tts: TtsHelper, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Button(onClick = onBack) { Text("← 返回首页") }
        Text("日常用语 · 点句子听发音", fontSize = 26.sp)

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PepContent.grade3Units.forEach { unit ->
                item {
                    Text(
                        unit.title,
                        fontSize = 22.sp,
                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                    )
                }
                items(unit.phrases) { phrase ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { tts.speak(phrase.en) }
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(phrase.en, fontSize = 22.sp)
                            Text(phrase.zh, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingScreen(tts: TtsHelper, onBack: () -> Unit) {
    var selectedUnit by remember { mutableIntStateOf(0) }
    val unit = PepContent.grade3Units[selectedUnit]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Button(onClick = onBack) { Text("← 返回首页") }
        Text("课本点读", fontSize = 26.sp)

        LazyRow(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PepContent.grade3Units.forEachIndexed { index, u ->
                item {
                    FilterChip(
                        selected = index == selectedUnit,
                        onClick = { selectedUnit = index },
                        label = { Text("U${u.unit}") }
                    )
                }
            }
        }

        Text(unit.title, fontSize = 22.sp)

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text("核心词汇", fontSize = 20.sp, modifier = Modifier.padding(top = 12.dp))
            }
            items(unit.words) { word ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tts.speak(word.en) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(word.en, fontSize = 24.sp)
                    Text(word.zh, fontSize = 18.sp)
                }
                HorizontalDivider()
            }

            item {
                Text("核心句型", fontSize = 20.sp, modifier = Modifier.padding(top = 16.dp))
            }
            items(unit.phrases) { phrase ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tts.speak(phrase.en) }
                        .padding(vertical = 10.dp)
                ) {
                    Text(phrase.en, fontSize = 22.sp)
                    Text(phrase.zh, fontSize = 16.sp)
                }
                HorizontalDivider()
            }
        }
    }
}

class TtsHelper(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            ready = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            if (ready) {
                tts.setSpeechRate(0.75f)
                tts.setPitch(1.05f)
            }
        }
    }

    fun speak(text: String) {
        if (ready) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kids_tts")
        }
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}

data class Phrase(val en: String, val zh: String)
data class WordItem(val en: String, val zh: String)

data class UnitContent(
    val unit: Int,
    val title: String,
    val phrases: List<Phrase>,
    val words: List<WordItem>
)

object PepContent {
    val grade3Units = listOf(
        UnitContent(
            unit = 1,
            title = "Unit 1 Hello!",
            phrases = listOf(
                Phrase("Hello!", "你好！"),
                Phrase("Hi!", "你好！"),
                Phrase("What's your name?", "你叫什么名字？"),
                Phrase("My name's Chen Jie.", "我的名字是陈洁。"),
                Phrase("Goodbye!", "再见！"),
                Phrase("I have a ruler.", "我有一把尺子。"),
                Phrase("Me too!", "我也有！")
            ),
            words = listOf(
                WordItem("pen", "钢笔"),
                WordItem("pencil", "铅笔"),
                WordItem("ruler", "尺子"),
                WordItem("eraser", "橡皮"),
                WordItem("crayon", "蜡笔"),
                WordItem("bag", "书包")
            )
        ),
        UnitContent(
            unit = 2,
            title = "Unit 2 Colours",
            phrases = listOf(
                Phrase("Good morning!", "早上好！"),
                Phrase("Good afternoon!", "下午好！"),
                Phrase("Nice to meet you!", "见到你很高兴！"),
                Phrase("Colour it brown.", "把它涂成棕色。"),
                Phrase("Show me green.", "给我看看绿色。")
            ),
            words = listOf(
                WordItem("red", "红色"),
                WordItem("yellow", "黄色"),
                WordItem("green", "绿色"),
                WordItem("blue", "蓝色"),
                WordItem("black", "黑色"),
                WordItem("white", "白色")
            )
        ),
        UnitContent(
            unit = 3,
            title = "Unit 3 Look at me!",
            phrases = listOf(
                Phrase("Look at me!", "看我！"),
                Phrase("This is my face.", "这是我的脸。"),
                Phrase("Touch your nose.", "摸摸你的鼻子。"),
                Phrase("Let's go to school!", "让我们一起去上学！"),
                Phrase("OK!", "好的！")
            ),
            words = listOf(
                WordItem("head", "头"),
                WordItem("face", "脸"),
                WordItem("nose", "鼻子"),
                WordItem("mouth", "嘴"),
                WordItem("eye", "眼睛"),
                WordItem("ear", "耳朵")
            )
        ),
        UnitContent(
            unit = 4,
            title = "Unit 4 We love animals",
            phrases = listOf(
                Phrase("What's this?", "这是什么？"),
                Phrase("It's a dog.", "它是一只狗。"),
                Phrase("Cool! I like it.", "酷！我喜欢它。"),
                Phrase("Act like a cat.", "模仿一只猫。")
            ),
            words = listOf(
                WordItem("dog", "狗"),
                WordItem("cat", "猫"),
                WordItem("duck", "鸭子"),
                WordItem("pig", "猪"),
                WordItem("bird", "鸟"),
                WordItem("bear", "熊")
            )
        ),
        UnitContent(
            unit = 5,
            title = "Unit 5 Let's eat!",
            phrases = listOf(
                Phrase("I'm hungry.", "我饿了。"),
                Phrase("Have some bread.", "吃些面包吧。"),
                Phrase("Can I have some water?", "我可以喝点水吗？"),
                Phrase("Here you are.", "给你。"),
                Phrase("Thank you.", "谢谢你。")
            ),
            words = listOf(
                WordItem("bread", "面包"),
                WordItem("juice", "果汁"),
                WordItem("egg", "鸡蛋"),
                WordItem("milk", "牛奶"),
                WordItem("water", "水"),
                WordItem("cake", "蛋糕")
            )
        ),
        UnitContent(
            unit = 6,
            title = "Unit 6 Happy birthday!",
            phrases = listOf(
                Phrase("How old are you?", "你几岁了？"),
                Phrase("I'm six.", "我六岁。"),
                Phrase("Happy birthday!", "生日快乐！"),
                Phrase("How many plates?", "多少个盘子？"),
                Phrase("Five.", "五个。")
            ),
            words = listOf(
                WordItem("one", "一"),
                WordItem("two", "二"),
                WordItem("three", "三"),
                WordItem("four", "四"),
                WordItem("five", "五"),
                WordItem("six", "六")
            )
        )
    )
}
