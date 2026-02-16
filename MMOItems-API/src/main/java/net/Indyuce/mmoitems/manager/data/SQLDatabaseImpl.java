package net.Indyuce.mmoitems.manager.data;

import io.lumine.mythic.lib.data.DefaultOfflineDataHolder;
import io.lumine.mythic.lib.data.queue.DataLoadResult;
import io.lumine.mythic.lib.data.sql.SQLDatabase;
import io.lumine.mythic.lib.gson.JsonParser;
import io.lumine.mythic.lib.profile.SessionUpdateReason;
import net.Indyuce.mmocore.MMOCore;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.api.player.PlayerData;
import org.jetbrains.annotations.NotNull;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Level;

public class SQLDatabaseImpl extends SQLDatabase<PlayerData, DefaultOfflineDataHolder> {
    public SQLDatabaseImpl() {
        super(MMOItems.plugin, UUID_FIELD_NAME);
    }

    private static final String UUID_FIELD_NAME = "uuid";

    @Override
    protected void setupSQL() throws SQLException {

        // Create table if not exists
        executeUpdate("CREATE TABLE IF NOT EXISTS `" + userdataTableName + "` (" +
                UUID_FIELD_NAME + " VARCHAR(36) NOT NULL," +
                "json LONGTEXT," +
                "is_saved TINYINT," +
                "PRIMARY KEY (uuid));");
    }

    @NotNull
    @Override
    protected DataLoadResult loadDataFromResultSet(@NotNull PlayerData playerData, @NotNull ResultSet resultSet, boolean force) throws SQLException {

        var json = resultSet.getString("json");
        if (json != null && !json.isEmpty()) {
            playerData.loadFromJson(JsonParser.parseString(json));
            return new DataLoadResult(false, force);
        }

        return new DataLoadResult(true, force);
    }

    @Override
    public void saveData(@NotNull PlayerData data, @NotNull SessionUpdateReason reason) throws RuntimeException {

        final MySQLRequest request = new MySQLRequest(data.getEffectiveId());
        request.addData("json", data.toJson().toString());
        request.addData("is_saved", reason == SessionUpdateReason.AUTOSAVE ? 0 : 1);
        final var requestString = "INSERT INTO " + userdataTableName + request.getRequestString();

        try (var connection = this.getConnection();
             var statement = connection.prepareStatement(requestString)) {
            statement.executeUpdate();
        } catch (SQLException exception) {
            MMOCore.log(Level.WARNING, "Could not save player data of " + data.getEffectiveId() + ", saving to YAML instead");
            exception.printStackTrace();

            new YAMLDatabaseImpl().saveData(data, reason);
        }

    }

    @Override
    public DefaultOfflineDataHolder getOffline(@NotNull UUID uuid) {
        return new DefaultOfflineDataHolder(uuid);
    }
}
