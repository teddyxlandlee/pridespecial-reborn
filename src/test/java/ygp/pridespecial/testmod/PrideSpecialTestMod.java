package ygp.pridespecial.testmod;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ygp.pridespecial.BlankFlagShapeFactory;
import ygp.pridespecial.SingleColorFlagShapeFactory;

public class PrideSpecialTestMod {
    private static final Logger LOGGER = LoggerFactory.getLogger(PrideSpecialTestMod.class);

    public static void init() {
        var shapeType = BlankFlagShapeFactory.getShapeType();
        LOGGER.info("BlankFlag shape: {}", shapeType);
        shapeType = SingleColorFlagShapeFactory.getShapeType();
        LOGGER.info("SingleColor shape: {}", shapeType);

        var flag = SingleColorFlagShapeFactory.newFlag(0x017B92);   // color of ocean
        LOGGER.info("The ocean flag: {}", flag);
    }
}
