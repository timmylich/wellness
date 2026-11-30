/** Food described by an AI chat: the JSON the prompt asks for, and reading it back from the reply. */
package io.github.timmylich.wellness.lib

import io.github.timmylich.wellness.data.Food
import io.github.timmylich.wellness.data.Nutrient
import io.github.timmylich.wellness.data.Per100
import io.github.timmylich.wellness.data.json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Every field of a product, empty, for the prompt. */
val FOOD_JSON_TEMPLATE = """
{
  "name": "",
  "brand": null,
  "aliases": [],
  "barcode": null,
  "servingG": 0,
  "per100g": {
${Nutrient.entries.joinToString(",\n") { "    \"${it.key}\": 0" }}
  }
}
""".trim()

private fun text(e: JsonElement?) = (e as? JsonPrimitive)?.contentOrNull?.trim()?.ifEmpty { null }

/** Numbers may come as strings ("12,5"); negative ones are dropped. */
private fun number(e: JsonElement?): Double? =
  text(e)?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { Math.round(it * 100) / 100.0 }

/** Reads the JSON from an AI reply (text or code fences around it are fine); null without a name or calories. */
fun parseFoodJson(reply: String): Food? {
  val start = reply.indexOf('{')
  val end = reply.lastIndexOf('}')
  if (start < 0 || end < start) return null
  val o = runCatching { json.parseToJsonElement(reply.substring(start, end + 1)) }.getOrNull() as? JsonObject ?: return null
  val per100 = o["per100g"] as? JsonObject ?: return null
  val food = Food(
    id = "", name = text(o["name"]) ?: return null, brand = text(o["brand"]),
    aliases = (o["aliases"] as? JsonArray)?.mapNotNull(::text)?.ifEmpty { null },
    barcode = text(o["barcode"])?.filter { it.isDigit() }?.ifEmpty { null },
    servingG = number(o["servingG"])?.takeIf { it > 0 },
    per100g = Per100.of(Nutrient.entries.associateWith { number(per100[it.key]) }),
  )
  return food.takeIf { it.per100g.kcal != null }
}
