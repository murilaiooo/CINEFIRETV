package com.lumora

import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import com.lumora.catalog.CatalogKind
import com.lumora.catalog.CatalogRepository
import com.lumora.catalog.ui.CatalogBrowserView
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.catalog.ui.dp
import android.view.Gravity
import com.lumora.model.MediaType

internal fun MainActivity.usesNativeDiscovery()=isTv&&!isSimpleMode()&&!catalogLegacyBypass

/**
 * TV live channels reuse the very same header class as the catalog.
 * Only the content below it differs. No duplicate legacy top navigation.
 */
internal fun MainActivity.showLegacyCatalogTopBar(takeFocus: Boolean = true, selectedIndex: Int = CatalogTopBar.LIVE) {
    if (!isTv || isSimpleMode()) return
    val header = liveCatalogTopBar ?: CatalogTopBar(
        this,
        CatalogTopBar.Actions(
            home = { showNativeDiscovery(null) },
            live = {
                val hasMenu = catchupChannels().isNotEmpty() || isMultiviewEnabled()
                if (hasMenu && activeTab == 0 && !showingSports) showLiveTabMenu()
                else selectTab(0)
            },
            sports = { if (showingSports) refreshSportsBoard(forceRefresh = true) else selectSports() },
            movies = { showNativeDiscovery(CatalogKind.MOVIE) },
            series = { showNativeDiscovery(CatalogKind.SERIES) },
            search = { showSearchDialog() },
            settings = { showProviderSettings() },
            more = { showCatalogMore() },
        ),
        onDown = onDown@{
            if (showingSports) {
                sportsScreen?.restoreFocus("hero")
                return@onDown
            }
            val content = when {
                showingCatchup -> binding.catchupContent
                activeTab == 1 -> binding.seriesContent
                activeTab == 2 -> binding.filmsContent
                activeTab == 0 && isShelfBrowse() -> binding.liveShelves
                else -> binding.liveContent
            }
            if (activeTab == 0 && isShelfBrowse()) {
                if (binding.liveShelves.adapter === liveGridAdapter) focusFirstLiveGridCard()
                else focusFirstShelfCard(binding.liveShelves)
            } else {
                val focused = (content as? androidx.recyclerview.widget.RecyclerView)
                    ?.findViewHolderForAdapterPosition(0)?.itemView
                if (focused?.requestFocus() != true && !content.requestFocus()) {
                    binding.categorySidebar.requestFocus()
                }
            }
        },
    ).also {
        binding.mainContent.addView(it, FrameLayout.LayoutParams(-1, dp(72), Gravity.TOP))
        liveCatalogTopBar = it
    }
    header.visibility = View.VISIBLE
    header.setSportsAvailable(sportsNavigationAvailable())
    header.setLiveMenuAvailable(isMultiviewEnabled() || catchupChannels().isNotEmpty())
    header.select(selectedIndex)
    binding.navRail.visibility = View.GONE
    if (takeFocus) header.post { if (header.isShown) header.focus(selectedIndex) }
}

/** The metadata surface is a native child of the existing mainContent/detail/player shell. */
internal fun MainActivity.showNativeDiscovery(kind:CatalogKind?,takeFocus:Boolean=true){
    activeSettingsOverlay?.dismiss();activeSearchOverlay?.dismiss()
    showingDiscover=false;showingDownloads=false;hideSports();hideCatchup();releaseLivePreview()
    liveCatalogTopBar?.visibility = View.GONE
    val browser=catalogBrowser?:run {
        val repository=CatalogRepository(cacheDir,{com.lumora.data.remote.tmdb.TmdbClient.KEYS}).apply{language=tmdbClient.languageTag}
        CatalogBrowserView(this,repository,scope,
            openTitle = { onDiscoverItemClick(it) },
            playTitle = { onDiscoverItemClick(it, playWhenReady = true) },
            resumeTitle = { onHomeItemClick(it) },
            favoriteTitle={toggleFavoriteVodItem(it)},
            search={showSearchDialog()},
            live={
                if(!hasLiveIptvProvider())AlertDialog.Builder(this).setTitle(R.string.catalog_live).setMessage(R.string.catalog_live_empty)
                    .setPositiveButton(R.string.catalog_settings){_,_->showProviderSettings()}.setNegativeButton(R.string.catalog_cancel,null).show()
                else {leaveNativeDiscovery();selectTab(0)}
            },
            sports = { leaveNativeDiscovery(); selectSports() },
            settings = { showProviderSettings() }, more = { showCatalogMore() },
            routeChanged={selected->showingHome=selected==null;activeTab=when(selected){CatalogKind.MOVIE->2;CatalogKind.SERIES->1;null->activeTab}},
            configure={saved->showTmdbKeyDialog(saved)},
            history = { buildHomeShelves().firstOrNull { it.title == getString(R.string.category_continue_watching) }
                ?.items.orEmpty().filter { it.mediaType != MediaType.LIVE } },
            progressFor = { item ->
                com.lumora.cache.PlaybackPositionStore.get(this, streamKey(item))
                    ?.takeIf { it.durationMs > 0 && it.positionMs > 0 }
                    ?.let { progress ->
                        com.lumora.catalog.ui.ResumeProgress(
                            (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f),
                            ((progress.durationMs - progress.positionMs).coerceAtLeast(0) + 59_999).div(60_000).toInt(),
                        )
                    }
            },
        ).also{view->binding.mainContent.addView(view,FrameLayout.LayoutParams(-1,-1));catalogBrowser=view}
    }
    hideLegacyChromeForCatalog()
    browser.setSportsAvailable(sportsNavigationAvailable())
    browser.show(kind, takeFocus)
}

private fun MainActivity.hideLegacyChromeForCatalog() {
    liveCatalogTopBar?.visibility = View.GONE
    binding.contentColumn.visibility = View.GONE
    binding.navRail.visibility = View.GONE
    binding.emptyState.visibility = View.GONE
    binding.statusRow.visibility = View.GONE
}

internal fun MainActivity.resumeNativeDiscovery(navigationFocus: Int? = null): Boolean {
    val browser = catalogBrowser ?: return false
    if (!usesNativeDiscovery()) return false
    hideLegacyChromeForCatalog()
    browser.resumeBrowsing(navigationFocus)
    return true
}
internal fun MainActivity.leaveNativeDiscovery(){
    val browser=catalogBrowser?:return
    if(browser.visibility!=View.VISIBLE)return
    browser.suspendBrowsing()
    binding.contentColumn.visibility=View.VISIBLE;binding.navRail.visibility=View.VISIBLE
    updateTopChromeVisibility()
}
private fun MainActivity.showCatalogMore(){
    val entries=listOf(
        getString(R.string.catalog_library_movies) to {leaveNativeDiscovery();catalogLegacyBypass=true;try{selectTab(2)}finally{catalogLegacyBypass=false}},
        getString(R.string.catalog_library_series) to {leaveNativeDiscovery();catalogLegacyBypass=true;try{selectTab(1)}finally{catalogLegacyBypass=false}},
        getString(R.string.catalog_legacy_search) to {showSearchDialog()},
        getString(R.string.catalog_configure) to {showTmdbKeyDialog{catalogBrowser?.show(null)}},
        getString(R.string.catalog_settings) to {showProviderSettings()}
    )
    AlertDialog.Builder(this).setTitle(R.string.catalog_more).setItems(entries.map{it.first}.toTypedArray()){_,index->entries[index].second()}.setNegativeButton(R.string.catalog_cancel,null).show()
}
