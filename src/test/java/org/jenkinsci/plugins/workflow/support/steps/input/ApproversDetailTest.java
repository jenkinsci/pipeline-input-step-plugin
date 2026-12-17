package org.jenkinsci.plugins.workflow.support.steps.input;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import hudson.model.User;
import java.util.stream.Collectors;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;

public class ApproversDetailTest {

    private static final String NEW_BUILD_PAGE = "new-build-page.flag.defaultValue";

    @Rule
    public JenkinsRule j = new JenkinsRule();

    @After
    public void clearFlag() {
        System.clearProperty(NEW_BUILD_PAGE);
    }

    @Test
    public void singleApproverIsADetail() throws Exception {
        System.setProperty(NEW_BUILD_PAGE, "true");
        WorkflowRun b = buildApprovedBy("alice");

        HtmlPage page = goTo(b);

        assertThat(legacyText(page), not(containsString("approved by user")));
        DomElement detail = page.querySelector("a.jenkins-details__item[href$='/user/alice']");
        assertThat(detail, notNullValue());
        assertThat(detail.getTextContent(), containsString("Approved by Alice Smith"));
    }

    @Test
    public void severalApproversOpenADialog() throws Exception {
        System.setProperty(NEW_BUILD_PAGE, "true");
        WorkflowRun b = buildApprovedBy("alice", "bob", "alice");

        HtmlPage page = goTo(b);

        assertThat(legacyText(page), not(containsString("approved by user")));
        DomElement button = page.querySelector("button.jenkins-details__item[data-type='dialog-opener']");
        assertThat(button, notNullValue());
        assertThat(button.getTextContent(), containsString("Approved by 2 users"));
        assertThat(page.querySelector("a.jenkins-details__item[href$='/user/alice']"), nullValue());
    }

    @Test
    public void classicPageKeepsTheSummary() throws Exception {
        WorkflowRun b = buildApprovedBy("alice");

        HtmlPage page = goTo(b);

        assertThat(page.getWebResponse().getContentAsString(), containsString("This was approved by user"));
        assertThat(page.querySelector("a[href$='/user/alice']").getTextContent(), endsWith("Alice Smith"));
    }

    private WorkflowRun buildApprovedBy(String... userIds) throws Exception {
        for (String id : userIds) {
            User.getById(id, true).setFullName(Character.toUpperCase(id.charAt(0)) + id.substring(1) + " Smith");
        }
        WorkflowJob p = j.createProject(WorkflowJob.class);
        p.setDefinition(new CpsFlowDefinition("echo 'hi'", true));
        WorkflowRun b = j.buildAndAssertSuccess(p);
        for (String id : userIds) {
            b.addAction(new ApproverAction(id));
        }
        b.save();
        return b;
    }

    private HtmlPage goTo(WorkflowRun b) throws Exception {
        JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false);
        return wc.goTo(b.getUrl());
    }

    /**
     * The text of the "Legacy" card, which recent cores hide when it's empty.
     */
    private static String legacyText(HtmlPage page) {
        return page.querySelectorAll(".jenkins-card").stream()
                .filter(card -> card.querySelector(".jenkins-card__title")
                        .getTextContent()
                        .strip()
                        .equals("Legacy"))
                .map(DomNode::getTextContent)
                .collect(Collectors.joining());
    }
}
