package io.github.asdru22.fridium.server.save;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;

/**
 * The JSON form of a {@link GameSave}, shared by every {@link SaveStore}.
 */
final class SaveJson {
    private SaveJson() {
    }

    static Json create() {
        var json = new Json(JsonWriter.OutputType.json);
        // Fields that do not exist (any more) are skipped, so older saves still read.
        json.setIgnoreUnknownFields(true);
        json.setUsePrototypes(false);
        return json;
    }
}
