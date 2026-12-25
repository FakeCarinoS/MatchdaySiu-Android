package com.fctools.matchdaysiu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.fctools.matchdaysiu.ui.MatchdayApp
import com.fctools.matchdaysiu.ui.theme.MatchdaySiuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MatchdaySiuTheme {
                MatchdayApp()
            }
        }
    }
}
