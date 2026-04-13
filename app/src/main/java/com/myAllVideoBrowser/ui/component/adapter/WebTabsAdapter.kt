package com.myAllVideoBrowser.ui.component.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.RecyclerView
import com.myAllVideoBrowser.R
import com.myAllVideoBrowser.databinding.ItemWebTabButtonBinding
import com.myAllVideoBrowser.ui.main.home.browser.webTab.WebTab

interface WebTabsListener {
    fun onCloseTabClicked(webTab: WebTab)
    fun onSelectTabClicked(webTab: WebTab)
}

class WebTabsAdapter(
    private var webTabs: List<WebTab>,
    private var webTabsListener: WebTabsListener
) : RecyclerView.Adapter<WebTabsAdapter.WebTabsViewHolder>() {

    class WebTabsViewHolder(val binding: ItemWebTabButtonBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(webTab: WebTab, webTabsListener: WebTabsListener) {
            with(binding) {
                val context = root.context
                root.setOnClickListener { webTabsListener.onSelectTabClicked(webTab) }
                closeTab.setOnClickListener { webTabsListener.onCloseTabClicked(webTab) }

                closeTab.visibility = if (webTab.isHome()) View.GONE else View.VISIBLE
                faviconTab.setImageBitmap(webTab.getFavicon())

                if (webTab.getFavicon() == null && !webTab.isHome()) {
                    faviconTab.setImageDrawable(
                        AppCompatResources.getDrawable(context, R.drawable.public_24px)
                    )
                }

                if (webTab.isHome()) {
                    faviconTab.setImageDrawable(
                        AppCompatResources.getDrawable(context, R.drawable.home_48px)
                    )
                    tabTitle.text = webTab.getTitle()
                } else {
                    tabTitle.text = if (webTab.getTitle().isEmpty()) webTab.getUrl() else webTab.getTitle()
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WebTabsViewHolder {
        val binding =
            ItemWebTabButtonBinding.inflate(LayoutInflater.from(parent.context), parent, false)

        return WebTabsViewHolder(binding)
    }

    override fun getItemCount() = webTabs.size

    override fun onBindViewHolder(holder: WebTabsViewHolder, position: Int) =
        holder.bind(webTabs[position], webTabsListener)

    fun setData(webTabs: List<WebTab>) {
        this.webTabs = webTabs
        notifyDataSetChanged()
    }
}
