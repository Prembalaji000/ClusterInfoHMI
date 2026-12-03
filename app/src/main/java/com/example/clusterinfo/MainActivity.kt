package com.example.clusterinfo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.clusterinfo.presentation.compose.ClusterScreenRouter
import com.example.clusterinfo.ui.theme.ClusterInfoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClusterInfoTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ClusterScreenRouter()
                }
            }
        }
    }
}
