package com.omfgtv.docs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.omfgtv.docs.ui.DocsNav

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DocsApp
        setContent {
            MaterialTheme {
                DocsNav(app.container)
            }
        }
    }
}
