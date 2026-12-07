# Atlas Forge Engineering Handbook

This handbook describes how the fictional Atlas Forge engineering team ships software. It is a portfolio sample.

A Sev-1 incident is a customer-facing outage of the platform API or the payments path. The primary on-call engineer acknowledges the page within 10 minutes and opens the incident channel #inc-YYYYMMDD. The status page is updated within 15 minutes of acknowledgement. Sev-2 is a degraded feature with a workaround. Sev-3 is a defect that can wait for the next business morning.

Code review needs 1 approval for an ordinary change. Changes that touch the payments/ or auth/ directories need 2 approvals, including one from the service owner. Reviewers look for tests, migration safety, and whether a feature flag is required.

The team is trunk-based. Production deploys happen on Tuesday and Thursday between 10:00 and 16:00 Africa/Casablanca. Sev-1 hotfixes may ship outside that window with the release captain present. Roll back with the command atlas deploy rollback followed by the release id, then page the release captain.

The monthly availability objective for the platform API is 99.9 percent. If half of the error budget is spent before the 15th of the month, feature work pauses and the week is spent on reliability. The release captain rotates every sprint and is named in the #releases channel topic.
