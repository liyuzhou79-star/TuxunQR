package com.tuxunqr.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tuxunqr.android.MainActivity
import com.tuxunqr.android.R

/** 1×1 widget: one tap straight into the scanner. */
class ScanWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        ids.forEach { id ->
            manager.updateAppWidget(id, WidgetViews.scan(context, id))
        }
    }
}

/** 1×1 widget: one tap straight into the create page (v1.0.91). */
class CreateWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        ids.forEach { id ->
            manager.updateAppWidget(id, WidgetViews.create(context, id))
        }
    }
}

/** 2×1 widget: scan on the left, create on the right. */
class DualWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        ids.forEach { id ->
            manager.updateAppWidget(id, WidgetViews.dual(context, id))
        }
    }
}

/**
 * RemoteViews wiring for both widgets. A tap fires MainActivity
 * with the same "target" extra launcher shortcuts use, so the
 * first-launch gating (theme pick, permission step) applies to
 * widget taps exactly like every other entry point.
 */
internal object WidgetViews {

    fun scan(context: Context, widgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_scan).apply {
            setOnClickPendingIntent(
                R.id.widget_root,
                targetIntent(
                    context,
                    WidgetLogic.targetFor(WidgetLogic.Zone.SCAN),
                    widgetId * 10 + 1
                )
            )
        }

    fun create(context: Context, widgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_create).apply {
            setOnClickPendingIntent(
                R.id.widget_root,
                targetIntent(
                    context,
                    WidgetLogic.targetFor(WidgetLogic.Zone.CREATE),
                    widgetId * 10 + 4
                )
            )
        }

    fun dual(context: Context, widgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_dual).apply {
            setOnClickPendingIntent(
                R.id.widget_scan_zone,
                targetIntent(
                    context,
                    WidgetLogic.targetFor(WidgetLogic.Zone.SCAN),
                    widgetId * 10 + 2
                )
            )
            setOnClickPendingIntent(
                R.id.widget_create_zone,
                targetIntent(
                    context,
                    WidgetLogic.targetFor(WidgetLogic.Zone.CREATE),
                    widgetId * 10 + 3
                )
            )
        }

    private fun targetIntent(
        context: Context,
        target: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(MainActivity.EXTRA_TARGET, target)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
