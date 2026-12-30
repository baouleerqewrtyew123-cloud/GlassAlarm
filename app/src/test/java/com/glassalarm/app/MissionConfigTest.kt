package com.glassalarm.app

import com.glassalarm.app.data.Mission
import com.glassalarm.app.data.MissionCodec
import com.glassalarm.app.data.MissionType
import com.glassalarm.app.ui.ApologyTemplate
import com.glassalarm.app.ui.generateMathProblems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionConfigTest {

    @Test
    fun missionCodecRoundTripsEveryConfigurationField() {
        val mission = Mission(
            id = "m-1",
            type = MissionType.COLOR_TILES,
            aiItems = listOf("preset:cup", "red mug"),
            barcodeValue = "ABC-123",
            barcodeFormat = "QR",
            gridSize = 6,
            targetTiles = 7,
            phraseCount = 3,
            textLong = true,
            mathCount = 5,
            mathDifficulty = 2,
            barcodeScans = 3,
            shakeCount = 60,
            shakeStrength = 16.5f,
        )
        val restored = MissionCodec.fromJson(MissionCodec.toJson(mission))
        assertEquals(mission, restored)
    }

    @Test
    fun missingMissionFieldsFallBackToDefaults() {
        val legacy = org.json.JSONObject().put("id", "old").put("type", "math")
        val restored = MissionCodec.fromJson(legacy)!!
        assertEquals(MissionType.MATH, restored.type)
        assertEquals(4, restored.gridSize)
        assertEquals(5, restored.targetTiles)
        assertEquals(1, restored.phraseCount)
        assertEquals(3, restored.mathCount)
        assertEquals(1, restored.mathDifficulty)
        assertEquals(1, restored.barcodeScans)
        assertEquals(25, restored.shakeCount)
    }

    @Test
    fun mathGeneratorHonoursCountAndDifficulty() {
        for (difficulty in 0..2) {
            for (count in listOf(1, 3, 5)) {
                val problems = generateMathProblems(seed = 42L + difficulty * 10 + count, count = count, difficulty = difficulty)
                assertEquals(count, problems.size)
                assertTrue(problems.all { it.answer >= 0 })
                assertTrue(problems.all { it.text.isNotBlank() })
            }
        }
    }

    @Test
    fun hardMathProblemsStayPositive() {
        val problems = generateMathProblems(seed = 12345L, count = 5, difficulty = 2)
        assertTrue(problems.all { it.answer > 0 })
    }

    @Test
    fun apologyTemplateIgnoresCaseSpacingAndYo() {
        val template = "хозяин, прости меня... я твой кошкомальчик, **виновато опускаю ушки**, uwu :3 ^w^"
        val typed = "  Хозяин,  прости   меня...\nЯ твой кошкомальчик, **виновато опускаю ушки**, UWU :3 ^w^  "
        assertTrue(ApologyTemplate.matches(typed, template))
        assertEquals(
            ApologyTemplate.normalize(template),
            ApologyTemplate.normalize("ХОЗЯИН, ПРОСТИ МЕНЯ... Я ТВОЙ КОШКОМАЛЬЧИК, **ВИНОВАТО ОПУСКАЮ УШКИ**, UWU :3 ^W^"),
        )
    }

    @Test
    fun apologyTemplateAllowsTyposInTenWordsOnly() {
        val template = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen " +
            "fifteen sixteen seventeen eighteen nineteen twenty **act** uwu"
        assertTrue(ApologyTemplate.matches(template, template))
        val words = template.split(" ").toMutableList()
        for (i in 0 until 10) words[i] = "typo$i"
        assertTrue(ApologyTemplate.matches(words.joinToString(" "), template))
        words[10] = "typo10"
        assertTrue(!ApologyTemplate.matches(words.joinToString(" "), template))
    }

    @Test
    fun apologyTemplateRejectsUnrelatedText() {
        val template = "хозяин, прости меня... я твой кошкомальчик, **виновато опускаю ушки**, uwu :3 ^w^"
        assertTrue(!ApologyTemplate.matches("совсем другой текст", template))
        assertTrue(!ApologyTemplate.matches("", template))
    }
}