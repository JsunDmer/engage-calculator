package com.engage.core

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

/** 角色补充信息：入队章节、内置等级、上限修正。 */
class CharacterInfoTest {

    private val dataset: Dataset = DatasetLoader.parse(
        File("../app/src/main/assets/engage.json").readText()
    )

    @Test
    fun `every character has join chapter`() {
        val missing = dataset.characters.filter { it.joinChapter.isEmpty() }.map { it.name }
        assertTrue(missing.isEmpty(), "missing chapter: $missing")
    }

    @Test
    fun `internal level at least join level`() {
        dataset.characters.forEach { c ->
            assertTrue(c.internalLevel >= c.joinLevel, "${c.name} il=${c.internalLevel} < lv=${c.joinLevel}")
        }
    }

    @Test
    fun `prepromote internal levels spot check`() {
        // 凡德雷入队前视作基础职业练了 15 级：1 + 15 = 16
        assertEquals(16, dataset.characters.first { it.name == "凡德雷" }.internalLevel)
        // 莫布 12 + 20 = 32
        assertEquals(32, dataset.characters.first { it.name == "莫布" }.internalLevel)
        // 无内置等级的角色 il 等于显示等级
        assertEquals(1, dataset.characters.first { it.name == "柯岚" }.internalLevel)
    }

    @Test
    fun `cap modifier length and spot check`() {
        dataset.characters.forEach { c ->
            assertEquals(7, c.capModifier.size, "${c.name} capModifier size")
        }
        // 凡德雷：力+1 魔-1 技+1 速-2 幸0 防+3 魔防-2
        assertEquals(listOf(1, -1, 1, -2, 0, 3, -2), dataset.characters.first { it.name == "凡德雷" }.capModifier)
    }

    @Test
    fun `legacy json without new fields still parses`() {
        val legacy = DatasetLoader.parse(
            """{"stats":[],"starGrowth":15,"chars":[
                {"n":"测试","c":"僧侣","lv":1,"g":[],"b":[],"f":"","m":[],"rec":""}],"classes":[]}"""
        )
        val c = legacy.characters.first()
        assertEquals("", c.joinChapter)
        assertEquals(0, c.internalLevel)
        assertEquals("", c.personalSkill)
    }
}