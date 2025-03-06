package ru.artyom.thebudsapp.data

//data class RestType (val title: String, val RestReq: () -> Float)
//var RestRequets:List<RestType> = listOf(
//    RestType("GET", { RequestGET() }),
//    RestType("POST", { RequestPOST() })
//)

sealed class RestType(
    val title: String,
    val RestReq: () -> Float
){
    object GET : RestType(
        "GET",
        { RequestGET() }
    )
    object POST : RestType(
        "POST",
        { RequestPOST() }
    )
}

fun RequestGET(): Float {
    val delay=-1.0f;//Unsuccessful request to host

    return delay
}

fun RequestPOST(): Float {
    val delay=-1.0f;//Unsuccessful request to host

    return delay
}