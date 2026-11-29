# Executive Summary · VulnFollowUp

**The problem.** Financial entities depend on hundreds of software components and external ICT providers.
Every month new public vulnerabilities (CVEs) appear, and since January 2025 the European DORA regulation
requires banks and insurers to control their digital risks and the risk of their ICT providers.
Many small and medium entities still manage this with spreadsheets and emails, so they lose track of
what is fixed and what is still open.

**Our solution.** VulnFollowUp is a web and mobile platform that brings everything together in one place:

- an inventory of IT assets and the ICT providers behind them,
- vulnerabilities scored with the CVSS standard (versions 3.1 and 4.0), with the full history of reassessments,
- a remediation workflow with responsible people and evidence,
- automatic dependency audits with real public CVEs, launched from the app,
- three user roles (administrator, analyst and viewer) with secure login.

**Technology.** A Java Spring Boot REST API with a PostgreSQL database, and one Ionic + Angular code base
that works as a web application and as an Android app. Every change is checked automatically by a
CI/CD pipeline with security scanning.

**Target customers.** Small and medium financial entities (credit cooperatives, fintechs, insurance
brokers) that must comply with DORA but cannot afford large enterprise tools.

**Business model.** Software as a Service (SaaS) with a monthly subscription per number of assets.

**Value.** Less time spent on manual tracking, clear priorities based on CVSS, and evidence ready for
DORA supervisors.
