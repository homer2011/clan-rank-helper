package com.clanrankhelper;

import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import org.junit.Before;
import org.junit.Test;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Renders the overlay on a fake member list. Every member is a Recruit who should be a Sergeant.
 */
public class ClanChatOverlayTest
{
    private static final String[] NAMES = {"Active", "Inactive", "Hidden"};
    private static final String[] RANKS = {"Recruit", "Recruit", "Recruit"};
    private static final String[] LAST_SEEN = {daysAgo(3), daysAgo(90), "Not available"};
    private static final String[] JOINED = {daysAgo(400), daysAgo(400), daysAgo(400)};

    private final ClanRankHelperPlugin plugin = new ClanRankHelperPlugin();
    private final Map<Integer, Widget> widgets = new HashMap<>();
    private int maxInactiveDays;

    @Before
    public void setUp()
    {
        for (String name : NAMES)
        {
            plugin.getPendingRankChanges().put(name.toLowerCase(), "Sergeant");
        }
    }

    @Test
    public void skipsInactiveMembers()
    {
        maxInactiveDays = 30;
        render("Rank", RANKS, "Last seen", LAST_SEEN);
        assertNeedsChange("active", "hidden");
        assertTrue(plugin.getConfirmedOk().contains("inactive"));
        assertFalse(plugin.isLastSeenColumnMissing());
    }

    @Test
    public void columnOrderDoesNotMatter()
    {
        maxInactiveDays = 30;
        render("Last seen", LAST_SEEN, "Rank", RANKS);
        assertNeedsChange("active", "hidden");
    }

    @Test
    public void notAvailableIsNotARank()
    {
        String[] correct = {"Sergeant", "Sergeant", "Sergeant"};
        render("Last seen", LAST_SEEN, "Rank", correct);
        assertNeedsChange();
        assertEquals(3, plugin.getConfirmedOk().size());
    }

    @Test
    public void checksEveryoneWhenOff()
    {
        render("Rank", RANKS, "Last seen", LAST_SEEN);
        assertNeedsChange("active", "inactive", "hidden");
        assertFalse(plugin.isLastSeenColumnMissing());
    }

    @Test
    public void joinDateIsNotLastSeen()
    {
        maxInactiveDays = 30;
        render("Rank", RANKS, "Joined", JOINED);
        assertNeedsChange("active", "inactive", "hidden");
        assertTrue(plugin.isLastSeenColumnMissing());
    }

    private void assertNeedsChange(String... names)
    {
        assertEquals(java.util.Set.of(names), java.util.Set.copyOf(plugin.getConfirmedNeedsChange()));
    }

    private static String daysAgo(int days)
    {
        return LocalDate.now(ZoneOffset.UTC).minusDays(days)
            .format(DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.ENGLISH));
    }

    private void render(String header1, String[] column1, String header2, String[] column2)
    {
        Widget names = column(0, NAMES);
        Widget first = column(150, column1);
        Widget second = column(300, column2);
        widgets.put(InterfaceID.ClansMembers.INFINITE, widget("", new Rectangle(0, 0, 450, 300)));
        widgets.put(InterfaceID.ClansMembers.HEADER1, column(150, header1));
        widgets.put(InterfaceID.ClansMembers.HEADER2, column(300, header2));
        widgets.put(InterfaceID.ClansMembers.NAME, names);
        widgets.put(InterfaceID.ClansMembers.COLUMN1, first);
        widgets.put(InterfaceID.ClansMembers.COLUMN2, second);
        widgets.put(InterfaceID.ClansMembers.SCROLLCONTENTS,
            widget("", new Rectangle(0, 0, 450, 300), names, first, second));

        Client client = proxy(Client.class, (method, args) ->
        {
            if (!method.equals("getWidget"))
            {
                return null;
            }
            return widgets.get(args.length == 2 ? (int) args[0] << 16 | (int) args[1] : (int) args[0]);
        });
        ClanRankHelperConfig config = new ClanRankHelperConfig()
        {
            @Override
            public int maxInactiveDays()
            {
                return maxInactiveDays;
            }
        };

        Graphics2D graphics = new BufferedImage(450, 300, BufferedImage.TYPE_INT_ARGB).createGraphics();
        new ClanChatOverlay(client, plugin, config).render(graphics);
        graphics.dispose();
    }

    private static Widget column(int x, String... rows)
    {
        Widget[] cells = new Widget[rows.length];
        for (int i = 0; i < rows.length; i++)
        {
            cells[i] = widget(rows[i], new Rectangle(x, i * 25, 140, 20));
        }
        return widget("", new Rectangle(x, 0, 140, 300), cells);
    }

    private static Widget widget(String text, Rectangle bounds, Widget... children)
    {
        return proxy(Widget.class, (method, args) ->
        {
            switch (method)
            {
                case "getText":
                    return text;
                case "getBounds":
                    return bounds;
                case "getDynamicChildren":
                    return children;
                case "isHidden":
                    return false;
                default:
                    return null;
            }
        });
    }

    private interface Handler
    {
        Object call(String method, Object[] args);
    }

    private static <T> T proxy(Class<T> type, Handler handler)
    {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) ->
        {
            switch (method.getName())
            {
                case "equals":
                    return self == args[0];
                case "hashCode":
                    return System.identityHashCode(self);
                default:
                    return handler.call(method.getName(), args);
            }
        }));
    }
}
