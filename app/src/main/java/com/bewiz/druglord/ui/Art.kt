package com.bewiz.druglord.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bewiz.druglord.R
import com.bewiz.druglord.game.Encounter

object Art {
    val title = R.drawable.art_title
    val player = R.drawable.art_player
    val police = R.drawable.art_police
    val shark = R.drawable.art_shark
    val deal = R.drawable.art_deal
    val map = R.drawable.art_map
    val hospital = R.drawable.art_hospital
    val bank = R.drawable.art_bank
    val garage = R.drawable.art_garage
    val gunshop = R.drawable.art_gunshop
    val estate = R.drawable.art_estate
    val contacts = R.drawable.art_contacts

    fun good(i: Int) = when (i) {
        0 -> R.drawable.art_good_coke
        1 -> R.drawable.art_good_hrn
        2 -> R.drawable.art_good_lsd
        3 -> R.drawable.art_good_mdma
        4 -> R.drawable.art_good_shrm
        5 -> R.drawable.art_good_weed
        6 -> R.drawable.art_good_spd
        else -> R.drawable.art_good_lude
    }

    fun vehicle(i: Int) = when (i) {
        2 -> R.drawable.art_veh_muscle
        3 -> R.drawable.art_veh_van
        4 -> R.drawable.art_veh_suv
        else -> R.drawable.art_veh_beater
    }

    fun rival(name: String) = when (name) {
        "Viper" -> R.drawable.art_viper
        "Mama Lin" -> R.drawable.art_mama
        else -> R.drawable.art_dex
    }

    fun encounter(e: Encounter, rivals: List<com.bewiz.druglord.game.Rival>) = when (e) {
        is Encounter.Fight -> when (e.kind) {
            com.bewiz.druglord.game.FightKind.COPS -> police
            com.bewiz.druglord.game.FightKind.SHARK -> shark
            com.bewiz.druglord.game.FightKind.RIVAL ->
                rivals.getOrNull(e.rival)?.let { rival(it.name) } ?: shark
        }
        is Encounter.Offer -> when (e.kind) {
            com.bewiz.druglord.game.OfferKind.DEAL, com.bewiz.druglord.game.OfferKind.INTEL,
            com.bewiz.druglord.game.OfferKind.HOTMERCH -> deal
            com.bewiz.druglord.game.OfferKind.SNITCH -> contacts
            com.bewiz.druglord.game.OfferKind.MULE -> R.drawable.art_veh_van
            else -> player
        }
        else -> player
    }
}

@Composable
fun ArtImage(res: Int, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Crop) {
    Image(painterResource(res), contentDescription = null, modifier = modifier, contentScale = scale)
}
