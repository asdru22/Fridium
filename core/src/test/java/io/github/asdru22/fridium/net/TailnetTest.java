package io.github.asdru22.fridium.net;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.*;

class TailnetTest {
    @ParameterizedTest
    @ValueSource(strings = {"100.64.0.1", "100.127.255.254", "100.101.102.103", "fd7a:115c:a1e0::1", "127.0.0.1", "::1"})
    void thisComputerAndTheTailnetMayJoin(String address) throws UnknownHostException {
        assertTrue(Tailnet.mayJoin(InetAddress.getByName(address)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"192.168.1.5", "10.0.0.2", "100.63.255.255", "100.128.0.1", "8.8.8.8", "fd00::1", "fe80::1"})
    void anyoneElseMayNot(String address) throws UnknownHostException {
        assertFalse(Tailnet.mayJoin(InetAddress.getByName(address)));
    }
}
