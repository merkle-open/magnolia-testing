package com.merkle.oss.magnolia.testing;

import static io.smallrye.common.constraint.Assert.assertTrue;
import static org.junit.jupiter.api.Assertions.*;

import info.magnolia.cms.security.User;
import info.magnolia.context.MgnlContext;
import info.magnolia.objectfactory.Components;
import info.magnolia.repository.RepositoryConstants;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import javax.jcr.Node;
import javax.jcr.RepositoryException;
import javax.jcr.Session;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.merkle.oss.magnolia.testing.configuration.TestConfiguration;
import com.merkle.oss.magnolia.testing.repository.Repository;
import com.merkle.oss.magnolia.testing.servlet.Request;

import jakarta.servlet.http.HttpServletRequest;

@ExtendWith(MagnoliaIntegrationTestExtension.class)
@TestConfiguration(magnoliaProperties = { "/magnolia-testing.properties" })
class SampleIntegrationTest {

    @Test
    void moduleStart() {
        final SomeModule someModule = Components.getComponent(SomeModule.class);
        assertTrue(someModule.isStarted());
    }

    @Repository(workspaces = {@Repository.Workspace(name = RepositoryConstants.WEBSITE, xml = "jcr.xml")})
    @Test
    void someMethod() throws RepositoryException {
        final Session session = MgnlContext.getJCRSession(RepositoryConstants.WEBSITE);
        final Node node = session.getRootNode().getNode("0");
        final SomeInterface someInterface = Components.getComponent(SomeInterface.class);
        assertEquals("some value 42!", someInterface.someMethod(node));
    }

    @Repository(workspaces = {@Repository.Workspace(name = RepositoryConstants.WEBSITE, xml = "jcr-custom-nodetype.xml")})
    @Test
    void customNodeType() throws RepositoryException {
        final Session session = MgnlContext.getJCRSession(RepositoryConstants.WEBSITE);
        final Node node = session.getRootNode().getNode("0");
        final SomeInterface someInterface = Components.getComponent(SomeInterface.class);
        assertEquals("some value 42!", someInterface.someMethod(node));
    }

    @Repository(workspaces = {@Repository.Workspace(name = "testing", xml = "jcr.xml")})
    @Test
    void customWorkspace() throws RepositoryException {
        final Session session = MgnlContext.getJCRSession("testing");
        final Node node = session.getRootNode().getNode("0");
        final SomeInterface someInterface = Components.getComponent(SomeInterface.class);
        assertEquals("some value 42!", someInterface.someMethod(node));
    }

    /**
     * see {@link com.merkle.oss.magnolia.testing.configuration.setup.ConfigureTestUsersTask}
     */
    @Request(user = @Request.User(username = "tester", password = "testerPass"))
    @Test
    void customUser() {
        final User user = MgnlContext.getUser();
        assertEquals("tester", user.getName());
    }

    @Request(user = @Request.User(username = "anonymous", password = ""))
    @Test
    void getAnonymousUser() {
        final User user = MgnlContext.getUser();
        assertEquals("anonymous", user.getName());
    }

    @Test
    void getDefaultUser() {
        final User user = MgnlContext.getUser();
        assertEquals("superuser", user.getName());
    }

    @Request(headers = {
            @Request.Header(key = "someKey", value = "someValue"),
            @Request.Header(key = "someOtherKey", value = "someValue"),
            @Request.Header(key = "someOtherKey", value = "someValue2")
    }, user = @Request.User(username = "tester", password = "testerPass"))
    @Test
    void customHeader() {
        final HttpServletRequest request = MgnlContext.getWebContext().getRequest();
        assertEquals("someValue", request.getHeader("someKey"));
        assertEquals("someValue", request.getHeader("someKey"));
        assertEquals(Set.of("someValue", "someValue2"), Set.copyOf(Collections.list(request.getHeaders("someOtherKey"))));

        final User user = MgnlContext.getUser(); //since Authorization is also a header test this as well
        assertEquals("tester", user.getName());
    }

    @Test
    void attributes() {
        final HttpServletRequest request = MgnlContext.getWebContext().getRequest();
        assertFalse(Set.copyOf(Collections.list(request.getAttributeNames())).contains("someKey"));
        assertNull(request.getAttribute("someKey"));

        request.setAttribute("someKey", 42);
        assertTrue(Set.copyOf(Collections.list(request.getAttributeNames())).contains("someKey"));
        assertEquals(42, request.getAttribute("someKey"));

        request.removeAttribute("someKey");
        assertFalse(Set.copyOf(Collections.list(request.getAttributeNames())).contains("someKey"));
        assertNull(request.getAttribute("someKey"));
    }

    @Request(parameters = {
            @Request.Parameter(key = "someKey", value = "someValue"),
            @Request.Parameter(key = "someOtherKey", value = "someValue"),
            @Request.Parameter(key = "someOtherKey", value = "someValue2")
    })
    @Test
    void customParameter() {
        final HttpServletRequest request = MgnlContext.getWebContext().getRequest();
        assertEquals("someValue", request.getParameter("someKey"));
        assertEquals("someValue", request.getParameter("someOtherKey"));
        assertEquals(Set.of("someValue", "someValue2"), Set.of(request.getParameterValues("someOtherKey")));

        assertEquals(Set.of("someKey", "someOtherKey"), Set.copyOf(Collections.list(request.getParameterNames())));
        final Map<String, String[]> parameterMap = request.getParameterMap();
        assertEquals(Set.of("someKey", "someOtherKey"), parameterMap.keySet());
        assertArrayEquals(new String[]{"someValue"}, parameterMap.get("someKey"));
        assertArrayEquals(new String[]{"someValue", "someValue2"}, parameterMap.get("someOtherKey"));
    }
}
