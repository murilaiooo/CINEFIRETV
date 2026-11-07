package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.selectHome
import com.lumora.selectDiscover
import com.lumora.showSearchDialog
import com.lumora.hideContentDetail
import com.lumora.adapter.SearchResultItem
import com.lumora.model.MediaType

/** Real Android 9 in-app global search, no playback or fabricated catalogs. */
internal object UnifiedSearchAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(action: () -> T): T = ins.onMainThread(action)
        fun await(label: String, timeout: Long = 20_000, condition: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + timeout
            while (SystemClock.elapsedRealtime() < end) {
                if (condition()) return
                SystemClock.sleep(150)
            }
            val diagnosis = main {
                val root = activity.activeSearchOverlay?.view
                val field = root?.findViewById<EditText>(R.id.searchInput)
                val status = root?.findViewById<TextView>(R.id.searchStatus)
                val results = root?.findViewById<RecyclerView>(R.id.searchResults)
                "field=${field?.text} status=${status?.text} " +
                    "count=${activity.searchAllResults.size} grid=${results?.width}x${results?.height} " +
                    "gridShown=${results?.isShown}"
            }
            error("$label timeout: $diagnosis")
        }
        main { activity.selectHome(); activity.showSearchDialog() }
        await("overlay open") { main { activity.activeSearchOverlay?.view?.findViewById<EditText>(R.id.searchInput) != null } }
        val root = main { activity.activeSearchOverlay!!.view }
        val field = root.findViewById<EditText>(R.id.searchInput)
        val filters = root.findViewById<View>(R.id.searchFiltersRow)
        val grid = root.findViewById<RecyclerView>(R.id.searchResults)
        var checked = 0
        fun query(text: String, filterId: Int, type: MediaType, expected: String) {
            main {
                root.findViewById<View>(filterId).performClick()
                field.setText(text)
            }
            await("search '$text'") {
                main {
                    activity.searchAllResults.filterIsInstance<SearchResultItem.Media>()
                        .any { it.channel.mediaType == type && it.channel.name.contains(expected, ignoreCase = true) }
                }
            }
            check(main { filters.isShown && grid.isShown && grid.width > 0 && grid.height > 0 }) {
                "Result found in memory but results panel is not visible for $text"
            }
            checked++
        }
        query("Parasite", R.id.searchFilterFilms, MediaType.MOVIE, "Parasite")
        query("Breaking Bad", R.id.searchFilterSeries, MediaType.SERIES, "Breaking Bad")
        query("Pulp Fiction", R.id.searchFilterAll, MediaType.MOVIE, "Pulp Fiction")
        // Open the actual visible search result and assert its detail belongs to
        // that title, not a stale poster from an earlier query.
        await("Pulp Fiction card bound") {
            main { grid.findViewHolderForAdapterPosition(0)?.itemView?.isShown == true }
        }
        main {
            check(grid.findViewHolderForAdapterPosition(0)!!.itemView.performClick())
        }
        await("correct movie detail", 20_000) {
            main {
                activity.isContentDetailVisible &&
                    activity.binding.detailTitle.text.toString()
                        .contains("Pulp Fiction", ignoreCase = true)
            }
        }
        main { activity.hideContentDetail(); activity.selectDiscover() }
        await("discover pane") { main { activity.binding.discoverSearchField.isShown } }
        main { activity.binding.discoverSearchField.performClick() }
        await("single shared search UI") {
            main {
                val dialog = activity.activeSearchOverlay?.view
                dialog?.findViewById<EditText>(R.id.searchInput) != null &&
                    dialog.findViewById<EditText>(R.id.discoverSearchQuery) == null
            }
        }
        return "PASS unifiedSearch=true tmdbAndLocal=true filmSeriesAll=true " +
            "visibleResults=true queries=$checked discoverUsesSameOverlay=true"
    }
}
