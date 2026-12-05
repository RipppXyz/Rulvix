package com.zobaer53.zedmovies.navigation

/**
 * Serial TV yang belum rilis (diisi banner beranda). Serial seperti ini tetap dibuka lewat halaman
 * detail (Play-nya terkunci), bukan langsung ke player.
 */
object ReleaseGate {
    @Volatile
    var unreleasedTvIds: Set<Int> = emptySet()
}
