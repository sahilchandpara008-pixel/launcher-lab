package com.example.launcherlab

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

/** One installed app shown in the grid. */
data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable
)

/** One invented card in the sample feed. Locked cards open after a rewarded ad. */
data class FeedItem(
    val title: String,
    val tag: String,
    val color: Int,
    val locked: Boolean
)

class AppAdapter(
    private val onClick: (AppEntry) -> Unit
) : RecyclerView.Adapter<AppAdapter.Holder>() {

    private var apps: List<AppEntry> = emptyList()

    fun submit(newApps: List<AppEntry>) {
        apps = newApps
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.appIcon)
        val label: TextView = view.findViewById(R.id.appLabel)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false)
        return Holder(view)
    }

    override fun getItemCount(): Int = apps.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val app = apps[position]
        holder.icon.setImageDrawable(app.icon)
        holder.label.text = app.label
        holder.itemView.setOnClickListener { onClick(app) }
    }
}

class FeedAdapter(
    private val items: List<FeedItem>,
    private val isUnlocked: (FeedItem) -> Boolean,
    private val onClick: (FeedItem) -> Unit
) : RecyclerView.Adapter<FeedAdapter.Holder>() {

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val card: MaterialCardView = view.findViewById(R.id.feedCard)
        val title: TextView = view.findViewById(R.id.feedTitle)
        val tag: TextView = view.findViewById(R.id.feedTag)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_feed, parent, false)
        return Holder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        val showLock = item.locked && !isUnlocked(item)
        holder.card.setCardBackgroundColor(item.color)
        holder.card.alpha = if (showLock) 0.6f else 1f
        holder.title.text = item.title
        holder.tag.text = if (showLock) {
            holder.itemView.context.getString(R.string.locked_tag)
        } else {
            item.tag
        }
        holder.itemView.setOnClickListener { onClick(item) }
    }
}
