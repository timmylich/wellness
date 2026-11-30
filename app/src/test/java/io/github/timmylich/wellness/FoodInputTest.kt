/** Food JSON from an AI reply, and fractional piece counts in the log. */
package io.github.timmylich.wellness

import io.github.timmylich.wellness.data.Food
import io.github.timmylich.wellness.data.FoodEntry
import io.github.timmylich.wellness.data.Nutrient
import io.github.timmylich.wellness.data.json
import io.github.timmylich.wellness.data.withCount
import io.github.timmylich.wellness.lib.FOOD_JSON_TEMPLATE
import io.github.timmylich.wellness.lib.parseFoodJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodInputTest {
  @Test fun readsTheTemplateFilledIn() {
    val filled = FOOD_JSON_TEMPLATE.replace("\"name\": \"\"", "\"name\": \"Плов\"").replace(": 0", ": 7.256")
      .replace("\"aliases\": []", "\"aliases\": [\"Pilaf\"]").replace("\"barcode\": null", "\"barcode\": \"460 123\"")
    val f = parseFoodJson("Вот JSON:\n```json\n$filled\n```\nПриятного аппетита!")!!
    assertEquals("Плов", f.name)
    assertNull(f.brand)
    assertEquals(listOf("Pilaf"), f.aliases)
    assertEquals("460123", f.barcode)
    assertEquals(7.26, f.servingG!!, 0.0)
    for (n in Nutrient.entries) assertEquals(n.key, 7.26, f.per100g[n]!!, 0.0)
  }

  @Test fun toleratesStringsAndRejectsGarbage() {
    val f = parseFoodJson("""{"name":"A","per100g":{"kcal":"12,5","fat":null,"sugar":-1}}""")!!
    assertEquals(12.5, f.per100g.kcal!!, 0.0)
    assertNull(f.per100g.fat)
    assertNull(f.per100g.sugar)
    for (bad in listOf("", "}{", "hello", "{\"name\":", """{"name":"A","per100g":{}}""", """{"per100g":{"kcal":1}}""", """{"name":"A","per100g":5}"""))
      assertNull(bad, parseFoodJson(bad))
  }

  @Test fun pieceCountsRoundTrip() {
    val e = FoodEntry("e", "2026-11-30", 0, food = Food("f", "F"), grams = 150.0)
    // Older versions read "pieces" as a whole number, so fractions are kept apart.
    val half = json.encodeToString(FoodEntry.serializer(), e.withCount(1.5))
    assertFalse("\"pieces\"" in half)
    assertEquals(1.5, json.decodeFromString(FoodEntry.serializer(), half).count!!, 0.0)
    assertTrue("\"pieces\":2" in json.encodeToString(FoodEntry.serializer(), e.withCount(1.5).withCount(2.0)))
    assertEquals(2.0, e.withCount(1.5).withCount(2.0).count!!, 0.0)
    assertNull(e.withCount(1.5).withCount(1.0).count)
  }
}
