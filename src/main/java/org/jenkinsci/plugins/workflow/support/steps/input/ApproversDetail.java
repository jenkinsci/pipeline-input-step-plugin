package org.jenkinsci.plugins.workflow.support.steps.input;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.Functions;
import hudson.model.Run;
import hudson.model.User;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * Shows who approved the input steps of a build in the details of the build page.
 */
@Restricted(NoExternalUse.class)
public final class ApproversDetail extends Detail {

    private final List<Approver> approvers;

    ApproversDetail(Run<?, ?> run, List<Approver> approvers) {
        super(run);
        this.approvers = approvers;
    }

    public List<Approver> getApprovers() {
        return approvers;
    }

    @Override
    public String getIconClassName() {
        return "symbol-person-circle";
    }

    @Override
    public String getDisplayName() {
        return approvers.size() == 1
                ? Messages.ApproversDetail_one(approvers.get(0).getDisplayName())
                : Messages.ApproversDetail_many(approvers.size());
    }

    @Restricted(NoExternalUse.class)
    public static final class Approver {
        private final String id;
        private final User user;

        Approver(String id) {
            this.id = id;
            this.user = User.getById(id, false);
        }

        public String getDisplayName() {
            return user != null ? user.getDisplayName() : id;
        }

        /**
         * @return the user's URL relative to the root URL, or {@code null} if the user doesn't exist
         */
        public @CheckForNull String getUrl() {
            return user != null ? user.getUrl() : null;
        }

        public @CheckForNull String getAvatar() {
            return user != null ? Functions.getAvatar(user, "48x48") : null;
        }
    }

    @Extension
    @Restricted(NoExternalUse.class)
    public static final class FactoryImpl extends DetailFactory<Run> {
        @Override
        public Class<Run> type() {
            return Run.class;
        }

        @NonNull
        @Override
        public List<? extends Detail> createFor(@NonNull Run target) {
            List<ApproverAction> actions = target.getActions(ApproverAction.class);
            if (actions.isEmpty()) {
                return List.of();
            }
            Set<String> ids = new LinkedHashSet<>();
            for (ApproverAction action : actions) {
                ids.add(action.getUserId());
            }
            return List.of(
                    new ApproversDetail(target, ids.stream().map(Approver::new).toList()));
        }
    }
}
