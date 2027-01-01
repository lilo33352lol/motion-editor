package com.motioneditor.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.motioneditor.app.ui.EditorScreen
import com.motioneditor.app.ui.theme.BgDeep
import com.motioneditor.app.ui.theme.MotionEditorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MotionEditorTheme {
                Surface(color = BgDeep) {
                    EditorScreen()
                }
            }
        }
    }
}
