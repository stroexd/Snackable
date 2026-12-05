package app.snackable

import app.snackable.data.Platform
import app.snackable.data.Source

fun fixture(name: String): String = object {}.javaClass.getResource("/fixtures/$name")!!.readText()

fun source(description: String, title: String = description.lineSequence().first(), platform: Platform = Platform.TIKTOK) =
    Source(platform, "https://vm.tiktok.com/ZMabc/", title, description, null, null, null)
