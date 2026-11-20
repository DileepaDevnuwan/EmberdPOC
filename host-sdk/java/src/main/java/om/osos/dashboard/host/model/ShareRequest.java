package om.osos.dashboard.host.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ShareRequest(
        List<ShareEntry> shares) {

    public ShareRequest {
        shares = shares == null ? List.of() : List.copyOf(shares);
    }

    public static ShareRequest of(ShareEntry... shares) {
        return new ShareRequest(List.of(shares));
    }
}
