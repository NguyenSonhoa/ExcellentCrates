package su.nightexpress.excellentcrates.hologram;

import org.jetbrains.annotations.NotNull;
import su.nightexpress.excellentcrates.Placeholders;
import su.nightexpress.nightcore.config.FileConfig;
import su.nightexpress.nightcore.config.Writeable;
import su.nightexpress.nightcore.util.Lists;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static su.nightexpress.excellentcrates.Placeholders.CRATE_ID;
import static su.nightexpress.excellentcrates.Placeholders.CRATE_NAME;
import static su.nightexpress.nightcore.util.text.night.wrapper.TagWrappers.*;

public class HologramTemplate implements Writeable {

    private final String id;
    private final List<String> text;

    public HologramTemplate(@NotNull String id, @NotNull List<String> text) {
        this.id = id.toLowerCase();
        this.text = text;
    }

    @NotNull
    public static HologramTemplate read(@NotNull FileConfig config, @NotNull String path, @NotNull String id) {
        List<String> text = config.getStringList(path + ".Text");

        return new HologramTemplate(id, text);
    }

    @NotNull
    public static Map<String, HologramTemplate> getDefaultTemplates() {
        Map<String, HologramTemplate> map = new HashMap<>();

        HologramTemplate template1 = new HologramTemplate(Placeholders.DEFAULT, Lists.newList(
            GRADIENT.with("#F6D365", "#7DF9D4").wrap(BOLD.wrap(CRATE_NAME)),
            COLOR.with("#D8E7DE").wrap("Lượt: ") + COLOR.with("#F6D365").wrap("%excellentcrates_openings_available_" + CRATE_ID + "%"),
            COLOR.with("#8FA79A").wrap("Trái ") + COLOR.with("#7DF9D4").wrap("xem") + COLOR.with("#8FA79A").wrap(" | Phải ") + COLOR.with("#F6D365").wrap("mở"))
        );

        HologramTemplate template2 = new HologramTemplate("tien_duyen", Lists.newList(
            COLOR.with("#BFA7FF").wrap(BOLD.wrap("TIÊN DUYÊN")),
            GRADIENT.with("#F6D365", "#FFB86C").wrap(BOLD.wrap(CRATE_NAME)),
            COLOR.with("#8FA79A").wrap("Trái xem | Phải mở"))
        );

        map.put(template1.getId(), template1);
        map.put(template2.getId(), template2);

        return map;
    }

    @Override
    public void write(@NotNull FileConfig config, @NotNull String path) {
        config.set(path + ".Text", this.text);
    }

    @NotNull
    public String getId() {
        return this.id;
    }

    @NotNull
    public List<String> getText() {
        return new ArrayList<>(this.text);
    }
}
