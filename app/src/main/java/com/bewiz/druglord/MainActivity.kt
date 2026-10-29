package com.bewiz.druglord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.bewiz.druglord.ui.App
import com.bewiz.druglord.ui.DrugLordTheme
import com.bewiz.druglord.ui.GameViewModel

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DrugLordTheme {
                App(vm)
            }
        }
    }
}
