package com.example.motionpro

data class Quote(
    val id: String,
    val text: String,
    val author: String,
    val category: String, // ca_dao, ky_luat, khac_ky, hoc_tap, ban_linh, english, custom
    val isCustom: Boolean = false,
    val createdAt: Long = 0L
)