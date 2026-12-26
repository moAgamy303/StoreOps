package com.agamy.storeops

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.agamy.storeops.ui.StoreOpsAppScreen
import com.agamy.storeops.ui.theme.StoreOpsTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StoreOpsTheme {
                StoreOpsAppScreen()
            }
        }
    }
}