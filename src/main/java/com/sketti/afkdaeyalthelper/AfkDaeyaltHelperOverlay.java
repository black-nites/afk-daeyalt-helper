package com.sketti.afkdaeyalthelper;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Full-canvas blackout with a centered status line and an optional tick-cycle pie. */
class AfkDaeyaltHelperOverlay extends Overlay
{
	private final AfkDaeyaltHelperPlugin plugin;
	private final AfkDaeyaltHelperConfig config;

	@Inject
	AfkDaeyaltHelperOverlay(AfkDaeyaltHelperPlugin plugin, AfkDaeyaltHelperConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!plugin.overlayActive())
		{
			return null;
		}

		Dimension size = g.getClipBounds() != null ? g.getClipBounds().getSize() : new Dimension(765, 503);

		int remainingTicks = plugin.ticksRemaining();
		double remainingSeconds = remainingTicks * AfkDaeyaltHelperPlugin.tickSeconds();
		boolean flashing = config.enableFlash() && remainingSeconds <= config.flashThreshold();
		// Critical and overdue are escalating stretches of the same alert (yellow -> red ->
		// overdue), not independent triggers -- neither fires once flashing itself is off.
		boolean critical = flashing && remainingSeconds <= config.criticalThreshold();
		// Negative means the countdown has passed the guaranteed floor -- the real move window is
		// now open and the rock could move at any moment.
		boolean overdue = flashing && remainingSeconds < 0;

		Color overlayColor = config.overlayColor();
		g.setColor(new Color(overlayColor.getRed(), overlayColor.getGreen(), overlayColor.getBlue(), config.overlayOpacity()));
		g.fillRect(0, 0, size.width, size.height);

		g.setFont(new Font(config.fontFamily().toString(), config.fontStyle().getAwtStyle(), config.fontSize()));
		FontMetrics fm = g.getFontMetrics();
		int pieTop = (size.height + fm.getAscent()) / 2;

		if (config.displayMode() != AfkDaeyaltHelperConfig.DisplayMode.NONE)
		{
			String text = statusText(remainingTicks, remainingSeconds);
			Color textColor = alertColor(flashing, critical, overdue, config.fontColor());
			g.setColor(textColor);
			int x = (size.width - fm.stringWidth(text)) / 2;
			g.drawString(text, x, pieTop);
			pieTop += fm.getDescent() + 10;
		}

		if (config.showTickPie())
		{
			drawTickPie(g, size, pieTop, flashing, critical, overdue);
		}

		return size;
	}

	/** Pie fills clockwise from 12 o'clock toward the guaranteed move deadline. */
	private void drawTickPie(Graphics2D g, Dimension size, int top, boolean flashing, boolean critical, boolean overdue)
	{
		int d = config.tickPieSize();
		int px = (size.width - d) / 2;
		double fraction = plugin.tickCycleFraction();

		g.setColor(new Color(255, 255, 255, 60));
		g.draw(new Ellipse2D.Double(px, top, d, d));

		g.setColor(alertColor(flashing, critical, overdue, config.tickPieColor()));
		g.fill(new Arc2D.Double(px, top, d, d, 90, -360 * fraction, Arc2D.PIE));
	}

	/** Escalating order: overdue (past the guaranteed floor) > critical (final seconds) > flashing > the given default. */
	private Color alertColor(boolean flashing, boolean critical, boolean overdue, Color defaultColor)
	{
		if (overdue)
		{
			return config.overdueColor();
		}
		if (critical)
		{
			return config.criticalColor();
		}
		if (flashing)
		{
			return config.flashColor();
		}
		return defaultColor;
	}

	private String statusText(int remainingTicks, double remainingSeconds)
	{
		switch (config.displayMode())
		{
			case TICKS_REMAINING:
				return "~" + remainingTicks + " ticks left";
			case BOTH:
				return format(remainingSeconds) + " (" + remainingTicks + " ticks)";
			case TIME_REMAINING:
			default:
				return format(remainingSeconds);
		}
	}

	private static String format(double seconds)
	{
		int s = (int) Math.round(seconds);
		String sign = s < 0 ? "-" : "";
		int abs = Math.abs(s);
		return sign + String.format("%d:%02d", abs / 60, abs % 60);
	}
}
