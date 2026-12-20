package com.lzchyi.traffic.tv;

import org.junit.Test;
import static org.junit.Assert.*;

public class TotalsTest {
    @Test public void preservesUnclassifiedTraffic() {
        Totals v = new Totals();
        v.add(100,30,true,false);
        v.add(8,12,false,true);
        v.add(15,1,false,false);
        assertEquals(166,v.total());
        assertEquals(20,v.other());
        assertEquals(16,v.unclassified());
        assertEquals(43,v.by(1));
        assertEquals(123,v.by(3));
    }
    @Test public void watchExcludesOldUsageAndRejectsReset() {
        Totals v=new Totals();
        v.add(40000,200,true,false);
        String before=v.snapshot();
        v.add(100,12,false,true);
        assertTrue(v.subtract(before));
        assertEquals(112,v.total());
        assertEquals(12,v.otherUp);
        assertFalse(v.subtract(before));
    }
    @Test public void distinguishesMissingSamplesFromIdle() {
        assertEquals("— Mbps",Totals.rate(Totals.perSecond(4,2,1000)));
        assertEquals("— Mbps",Totals.rate(Totals.perSecond(0,100,6000)));
        assertEquals("0.0 Kbps",Totals.rate(Totals.perSecond(4,4,1000)));
        assertEquals("2.0 Mbps",Totals.rate(Totals.perSecond(4,500004,2000)));
        assertEquals("4.5 GB",Totals.bytes(4500000000L));
    }
}
