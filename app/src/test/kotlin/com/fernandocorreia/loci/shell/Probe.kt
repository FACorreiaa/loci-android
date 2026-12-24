package com.fernandocorreia.loci.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

/** A page that shows its route, how often it was tapped, and which view model it got. */
@Composable
internal fun Probe(route: Route, counter: Counter = viewModel { Counter() }) {
    var taps by rememberSaveable { mutableIntStateOf(0) }
    Column {
        Text("page ${route.contentKey}")
        Text("model ${counter.made}")
        TextButton({ taps++ }) { Text("taps $taps") }
    }
}

internal class Counter : ViewModel() {
    val made = ++count

    override fun onCleared() {
        cleared++
    }

    companion object {
        var count = 0
        var cleared = 0
    }
}
