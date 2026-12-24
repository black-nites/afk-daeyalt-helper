package com.sketti.afkdaeyalthelper;

import java.awt.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

/** Display, appearance, font, flash alert and timing options for the AFK Daeyalt Helper overlay. */
@ConfigGroup("afkdaeyalthelper")
public interface AfkDaeyaltHelperConfig extends Config
{
	@ConfigItem(
		position = 0,
		keyName = "enabled",
		name = "Enable AFK Daeyalt Helper",
		description = "Blacks out the screen while mining daeyalt essence, pausing when you click elsewhere or the rock moves"
	)
	default boolean enabled()
	{
		return true;
	}

	@ConfigSection(
		name = "Display",
		description = "Configure what information to display",
		position = 0
	)
	String DisplaySettings = "Display";

	@ConfigItem(
		position = 0,
		keyName = "displayMode",
		name = "Display Mode",
		description = "What the status text shows, or None to hide it (e.g. if you only want the tick pie)",
		section = DisplaySettings
	)
	default DisplayMode displayMode()
	{
		return DisplayMode.TIME_REMAINING;
	}

	@ConfigSection(
		name = "Appearance",
		description = "Configure overlay appearance",
		position = 1
	)
	String AppearanceSettings = "Appearance";

	@ConfigItem(
		position = 0,
		keyName = "overlayColor",
		name = "Overlay Color",
		description = "Color of the blackout overlay",
		section = AppearanceSettings
	)
	default Color overlayColor()
	{
		return Color.BLACK;
	}

	@Range(min = 0, max = 255)
	@ConfigItem(
		position = 1,
		keyName = "overlayOpacity",
		name = "Overlay Opacity",
		description = "Opacity of the blackout overlay (0-255)",
		section = AppearanceSettings
	)
	default int overlayOpacity()
	{
		return 200;
	}

	@ConfigItem(
		position = 2,
		keyName = "showTickPie",
		name = "Show Tick-Cycle Pie",
		description = "Show a small pie that fills up as the active rock approaches its move window",
		section = AppearanceSettings
	)
	default boolean showTickPie()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "tickPieColor",
		name = "Tick Pie Color",
		description = "Fill color of the tick-cycle pie",
		section = AppearanceSettings
	)
	default Color tickPieColor()
	{
		return Color.CYAN;
	}

	@Range(min = 10, max = 100)
	@ConfigItem(
		position = 4,
		keyName = "tickPieSize",
		name = "Tick Pie Size",
		description = "Diameter of the tick-cycle pie in pixels",
		section = AppearanceSettings
	)
	default int tickPieSize()
	{
		return 36;
	}

	@ConfigSection(
		name = "Font",
		description = "Configure text font settings",
		position = 2
	)
	String FontSettings = "Font";

	@ConfigItem(
		position = 0,
		keyName = "fontFamily",
		name = "Font Family",
		description = "Font family for the overlay text",
		section = FontSettings
	)
	default FontFamily fontFamily()
	{
		return FontFamily.SANS_SERIF;
	}

	@Range(min = 12, max = 200)
	@ConfigItem(
		position = 1,
		keyName = "fontSize",
		name = "Font Size",
		description = "Size of the overlay text",
		section = FontSettings
	)
	default int fontSize()
	{
		return 36;
	}

	@ConfigItem(
		position = 2,
		keyName = "fontColor",
		name = "Font Color",
		description = "Color of the overlay text",
		section = FontSettings
	)
	default Color fontColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(
		position = 3,
		keyName = "fontStyle",
		name = "Font Style",
		description = "Style of the overlay text",
		section = FontSettings
	)
	default FontStyle fontStyle()
	{
		return FontStyle.BOLD;
	}

	@ConfigSection(
		name = "Flash Alert",
		description = "Configure move-window flash alert",
		position = 3
	)
	String FlashSettings = "Flash Alert";

	@ConfigItem(
		position = 0,
		keyName = "enableFlash",
		name = "Enable Move-Window Flash",
		description = "Flash the text once the active rock could move at any moment",
		section = FlashSettings
	)
	default boolean enableFlash()
	{
		return true;
	}

	@Range(min = 0, max = 20)
	@ConfigItem(
		position = 1,
		keyName = "flashThreshold",
		name = "Flash Threshold (seconds)",
		description = "Start flashing this many seconds before the rock is guaranteed to have moved (the real move window is the last ~11s of each cycle)",
		section = FlashSettings
	)
	default int flashThreshold()
	{
		return 11;
	}

	@ConfigItem(
		position = 2,
		keyName = "flashColor",
		name = "Flash Color",
		description = "Color to flash during the move window",
		section = FlashSettings
	)
	default Color flashColor()
	{
		return Color.YELLOW;
	}

	@Range(min = 0, max = 10)
	@ConfigItem(
		position = 3,
		keyName = "criticalThreshold",
		name = "Critical Threshold (seconds)",
		description = "Switch to the critical color this many seconds before the rock is guaranteed to have moved",
		section = FlashSettings
	)
	default int criticalThreshold()
	{
		return 1;
	}

	@ConfigItem(
		position = 4,
		keyName = "criticalColor",
		name = "Critical Color",
		description = "Color to flash in the final seconds of the move window, after the flash color",
		section = FlashSettings
	)
	default Color criticalColor()
	{
		return Color.RED;
	}

	@ConfigItem(
		position = 5,
		keyName = "overdueColor",
		name = "Overdue Color",
		description = "Color once the countdown passes 0:00 -- the rock is now guaranteed to be able to move at any moment",
		section = FlashSettings
	)
	default Color overdueColor()
	{
		return Color.MAGENTA;
	}

	@ConfigSection(
		name = "Timing",
		description = "Configure overlay timing",
		position = 4
	)
	String TimingSettings = "Timing";

	@Range(min = 0, max = 30)
	@ConfigItem(
		position = 0,
		keyName = "activationDelay",
		name = "Activation Delay",
		description = "Seconds to wait before showing the overlay after you start mining",
		section = TimingSettings
	)
	default int activationDelay()
	{
		return 0;
	}

	@Range(min = 0, max = 30)
	@ConfigItem(
		position = 1,
		keyName = "hideDelay",
		name = "Hide Delay",
		description = "Seconds to wait, while paused with no new Mining XP, before fully resetting and forgetting the tracked rock",
		section = TimingSettings
	)
	default int hideDelay()
	{
		return 0;
	}

	@Getter
	@AllArgsConstructor
	enum DisplayMode
	{
		TIME_REMAINING("Time Remaining"),
		TICKS_REMAINING("Ticks Remaining"),
		BOTH("Both"),
		NONE("None");

		private final String label;

		@Override
		public String toString()
		{
			return label;
		}
	}

	@Getter
	@AllArgsConstructor
	enum FontFamily
	{
		SANS_SERIF("Sans Serif"),
		SERIF("Serif"),
		MONOSPACED("Monospaced"),
		DIALOG("Dialog"),
		DIALOG_INPUT("Dialog Input");

		private final String label;

		@Override
		public String toString()
		{
			return label;
		}
	}

	@Getter
	@AllArgsConstructor
	enum FontStyle
	{
		PLAIN("Plain", java.awt.Font.PLAIN),
		BOLD("Bold", java.awt.Font.BOLD),
		ITALIC("Italic", java.awt.Font.ITALIC),
		BOLD_ITALIC("Bold Italic", java.awt.Font.BOLD | java.awt.Font.ITALIC);

		private final String label;
		private final int awtStyle;

		@Override
		public String toString()
		{
			return label;
		}
	}
}
