package dev.solocoding.exception.mapper;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

/**
 * Test-only route that raises a genuine server fault. It exists to prove the
 * dedicated NotFoundException mapper does not steal the GenericExceptionMapper
 * path. Test sources are not part of the deployed application or contract.
 */
@Path("/fault-probe-0005")
public class FaultProbeResource {

    @GET
    public String fail() {
        throw new IllegalStateException("fault probe 0005");
    }
}
