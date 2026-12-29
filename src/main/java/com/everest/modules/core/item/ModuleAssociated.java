package com.everest.modules.core.item;

import com.everest.modules.core.Module;

public interface ModuleAssociated {
    Module getModule();

    boolean drops();
}
