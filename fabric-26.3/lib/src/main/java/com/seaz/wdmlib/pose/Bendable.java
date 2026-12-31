package com.seaz.wdmlib.pose;

/** What every player model gets by a mixin. */
public interface Bendable {

    /** Null until the model was bent for the first time. */
    Joints wdmlib$joints();

    /** Makes them when needed; null for a model without a skin, such as armor. */
    Joints wdmlib$makeJoints();
}
