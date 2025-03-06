package ru.artyom.thebudsapp.data

import ru.artyom.thebudsapp.R

/*val knownDeviceList = listOf(
    "realme Buds Air 5 Pro",
    "HUAWEI WATCH 4 Pro-E84",
    "dummy",
    "stub"
)*/

data class deviceObject (val name: String, val image: Int?, val video: Int?)

val knownDeviceList = listOf(
    deviceObject("realme Buds Air 5 Pro", R.drawable.realme_buds_air_5_pro, null),
    deviceObject("HUAWEI WATCH 4 Pro-E84", /*R.drawable.huawei_watch_4_pro_e84*/null, null),
    deviceObject("realme Buds Air 3", /*R.drawable.....*/null, null),
    deviceObject("dummy", null, null),
    deviceObject("stub", null, null)
)