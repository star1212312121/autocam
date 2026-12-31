package com.seaz.wdmlib.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.seaz.wdmlib.gui.TextFilter;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EditBox.class)
abstract class EditBoxMixin implements TextFilter {

    @Shadow
    private String value;

    @Shadow
    private int cursorPos;

    @Shadow
    private int highlightPos;

    @Shadow
    private Consumer<String> responder;

    @Unique
    private Predicate<String> wdmlib$filter;

    @Override
    public void wdmlib$setFilter(Predicate<String> filter) {
        wdmlib$filter = filter;
    }

    @WrapMethod(method = "setValue")
    private void wdmlib$setValue(String text, Operation<Void> original) {
        wdmlib$keepValid(() -> original.call(text));
    }

    @WrapMethod(method = "insertText")
    private void wdmlib$insert(String text, Operation<Void> original) {
        wdmlib$keepValid(() -> original.call(text));
    }

    @WrapMethod(method = "deleteCharsToPos")
    private void wdmlib$delete(int position, Operation<Void> original) {
        wdmlib$keepValid(() -> original.call(position));
    }

    /** Whoever listens only hears of texts that are allowed. */
    @Unique
    private void wdmlib$keepValid(Runnable change) {
        if (wdmlib$filter == null) {
            change.run();
            return;
        }

        String before = value;
        int cursor = cursorPos;
        int highlight = highlightPos;
        Consumer<String> listener = responder;
        String[] news = new String[1];
        responder = listener == null ? null : text -> news[0] = text;

        try {
            change.run();
        } finally {
            responder = listener;
        }

        if (!wdmlib$filter.test(value)) {
            value = before;
            cursorPos = cursor;
            highlightPos = highlight;
        } else if (news[0] != null) {
            listener.accept(news[0]);
        }
    }
}
