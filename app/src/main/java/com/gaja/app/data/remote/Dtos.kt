package com.gaja.app.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/*
 * DTOs for 서울특별시_대중교통환승경로 조회 서비스 (ws.bus.go.kr/api/rest/pathinfo), resultType=json.
 * Field names are from this API family; confirm them against the data.go.kr .docx guide.
 * Numbers arrive as strings, so every value is a String here and converted in [PathMapper].
 */

@Serializable
data class MsgHeader(
    val headerCd: String = "",
    val headerMsg: String = "",
    val itemCount: String? = null,
)

/**
 * The XML→JSON gateway turns a one-item list into a bare object, and an empty list into null,
 * so itemList stays raw JSON and [itemsOf] normalises it.
 */
@Serializable
data class MsgBody(val itemList: JsonElement? = null)

@Serializable
data class ApiEnvelope(
    val msgHeader: MsgHeader = MsgHeader(),
    val msgBody: MsgBody? = null,
)

fun itemsOf(body: MsgBody?): List<JsonElement> = when (val e = body?.itemList) {
    null, JsonNull -> emptyList()
    is JsonArray -> e
    is JsonObject -> listOf(e)
    else -> emptyList()
}

/** getLocationInfo item */
@Serializable
data class LocationDto(
    val poiId: String = "",
    val poiNm: String = "",
    val gpsX: String = "", // longitude
    val gpsY: String = "", // latitude
    val addr: String? = null, // not in the real API; mock only
)

/** getPathInfoBy* item: one route option */
@Serializable
data class PathItemDto(
    val distance: String = "0", // metres
    val time: String = "0",     // minutes
    val pathList: JsonElement? = null,
)

/** One ride (boarding → alighting) inside a route option */
@Serializable
data class PathLegDto(
    val fid: String? = null,
    val fname: String = "",
    val fx: String = "",
    val fy: String = "",
    val routeId: String? = null,
    val routeNm: String = "",
    val tid: String? = null,
    val tname: String = "",
    val tx: String = "",
    val ty: String = "",
    /** Mock-only extension: intermediate stops. The real API omits it, so legs draw as one segment. */
    val stops: List<StopDto>? = null,
)

@Serializable
data class StopDto(val name: String, val x: String, val y: String)
