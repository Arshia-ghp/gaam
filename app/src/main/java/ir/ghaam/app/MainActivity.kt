package ir.ghaam.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ir.ghaam.app.ui.GhaamRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val database = (application as GhaamApplication).database
            GhaamRoot(database = database)
        }
    }
}
