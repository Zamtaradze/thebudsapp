package ru.artyom.thebudsapp.data

import ru.artyom.thebudsapp.R

data class deviceObject (val name: List<String>, val image: Int?, val video: Int?)

val knownDeviceList = listOf(
    deviceObject(listOf("realme Buds Air 5 Pro"), null, R.raw.both480),
    //deviceObject(listOf("realme Buds Air8 Pro", "realme Buds Air 8 Pro"), null, R.raw.air8pro),
    deviceObject(listOf("realme Buds Air8 Pro", "realme Buds Air 8 Pro"), R.raw.buds8_alpha_webp, null),
    deviceObject(listOf("HUAWEI WATCH 4 Pro-E84"), null, R.raw.huawei_w4pro),
)
