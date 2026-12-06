package com.harmoni.menu.dashboard.layout.customer;

import com.harmoni.menu.dashboard.dto.CustomerDto;
import com.harmoni.menu.dashboard.dto.CustomerTransactionDto;
import com.harmoni.menu.dashboard.dto.LoyaltyProgressDto;
import com.harmoni.menu.dashboard.dto.LoyaltyRewardDto;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import org.apache.commons.lang3.ObjectUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Right-hand card of the Customer page: the selected customer's profile,
 * including the phone number and email.
 */
public class CustomerDetailCard extends VerticalLayout {

    private static final String DATE_TIME_PATTERN = "dd MMM yyyy HH:mm";

    private final VerticalLayout empty = new VerticalLayout();
    private final VerticalLayout content = new VerticalLayout();
    private final VerticalLayout transactionBody = new VerticalLayout();
    private final VerticalLayout loyaltyBody = new VerticalLayout();
    private final TabSheet detailTabs = new TabSheet();
    private final Tab transactionsTab = new Tab(Messages.get("customer.transactions.title"));
    private final Tab loyaltyTab = new Tab(Messages.get("customer.loyalty.title"));
    private List<LoyaltyProgressDto> loyaltyProgress = List.of();
    private List<LoyaltyRewardDto> loyaltyRewards = List.of();
    private final Span transactionPageLabel = new Span();
    private final Button transactionPrevious = new Button(VaadinIcon.ARROW_LEFT.create());
    private final Button transactionNext = new Button(VaadinIcon.ARROW_RIGHT.create());
    private final HorizontalLayout transactionFooter = new HorizontalLayout();

    private CustomerDto customer;
    private List<CustomerTransactionDto> transactions = List.of();
    private boolean transactionsLoading;
    private boolean transactionsFailed;
    private int transactionPageNumber = 1;
    private boolean transactionHasPrevious;
    private boolean transactionHasMore;

    private Runnable transactionPreviousListener;
    private Runnable transactionNextListener;

    public CustomerDetailCard() {
        addClassName("customer-detail-card");
        setPadding(false);
        setSpacing(false);
        setSizeFull();

        buildEmptyState();
        content.setPadding(false);
        content.setSpacing(false);
        content.setSizeFull();
        content.setVisible(false);

        loyaltyBody.addClassName("customer-loyalty");
        loyaltyBody.setPadding(false);
        loyaltyBody.setSpacing(false);

        transactionBody.addClassName("customer-transactions");
        transactionBody.setPadding(false);
        transactionBody.setSpacing(false);

        configureTransactionPager();
        configureDetailTabs();

        add(empty);
        setFlexGrow(1, empty);
    }

    /**
     * Builds the tabbed lower half of the detail pane so the loyalty summary and
     * the transaction history share one area instead of stacking and pushing the
     * profile off the visible card. Transactions are selected first because that
     * is what an operator most often opens a customer to inspect.
     */
    private void configureDetailTabs() {
        detailTabs.addClassName("customer-detail-tabs");
        detailTabs.setSizeFull();

        VerticalLayout transactionsPane = new VerticalLayout(transactionBody, transactionFooter);
        transactionsPane.setPadding(false);
        transactionsPane.setSpacing(false);
        transactionsPane.addClassName("customer-detail-tab-pane");

        VerticalLayout loyaltyPane = new VerticalLayout(loyaltyBody);
        loyaltyPane.setPadding(false);
        loyaltyPane.setSpacing(false);
        loyaltyPane.addClassName("customer-detail-tab-pane");

        detailTabs.add(transactionsTab, transactionsPane);
        detailTabs.add(loyaltyTab, loyaltyPane);
        detailTabs.setSelectedTab(transactionsTab);
    }

    private void configureTransactionPager() {
        transactionPrevious.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        transactionPrevious.getElement().setAttribute("title", Messages.get("action.previous"));
        transactionPrevious.addClickListener(event -> {
            if (transactionPreviousListener != null) {
                transactionPreviousListener.run();
            }
        });

        transactionNext.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        transactionNext.getElement().setAttribute("title", Messages.get("action.next"));
        transactionNext.addClickListener(event -> {
            if (transactionNextListener != null) {
                transactionNextListener.run();
            }
        });

        transactionPageLabel.addClassName("customer-transactions-page");
        transactionFooter.addClassName("customer-transactions-footer");
        transactionFooter.setWidthFull();
        transactionFooter.setAlignItems(Alignment.CENTER);
        transactionFooter.add(transactionPageLabel, transactionPrevious, transactionNext);
        transactionFooter.setFlexGrow(1, transactionPageLabel);
        transactionFooter.setVisible(false);
    }

    public void setTransactionsPreviousListener(Runnable listener) {
        this.transactionPreviousListener = listener;
    }

    public void setTransactionsNextListener(Runnable listener) {
        this.transactionNextListener = listener;
    }

    /**
     * Renders the given customer, or the empty state when {@code customer} is null.
     *
     * @param customer the selected customer
     */
    public void show(CustomerDto customer) {
        this.customer = customer;
        if (customer == null) {
            resetTransactions();
            removeAll();
            buildEmptyState();
            content.setVisible(false);
            add(empty);
            setFlexGrow(1, empty);
            return;
        }
        transactions = List.of();
        transactionsLoading = true;
        transactionsFailed = false;
        detailTabs.setSelectedTab(transactionsTab);
        render();
    }

    /**
     * Marks the transaction section as loading. The rows stay empty until
     * {@link #setTransactions(List)} or {@link #setTransactionsFailed()} lands.
     *
     * @param loading true while the history request is in flight
     */
    public void setTransactionsLoading(boolean loading) {
        this.transactionsLoading = loading;
        if (loading) {
            this.transactions = List.of();
            this.transactionsFailed = false;
        }
        renderTransactions();
    }

    /**
     * Replaces the transaction list with the loaded page, most recent first.
     *
     * @param transactions the transactions of the page, or {@code null}
     * @param page         the one-based page number
     * @param hasPrevious  true when an earlier page can be loaded
     * @param hasMore      true when a later page can be loaded
     */
    public void setTransactions(List<CustomerTransactionDto> transactions, int page,
                                boolean hasPrevious, boolean hasMore) {
        this.transactions = transactions == null ? List.of() : new ArrayList<>(transactions);
        this.transactionsLoading = false;
        this.transactionsFailed = false;
        this.transactionPageNumber = page;
        this.transactionHasPrevious = hasPrevious;
        this.transactionHasMore = hasMore;
        renderTransactions();
    }

    /**
     * Shows the failure state when the history request could not be completed.
     */
    public void setTransactionsFailed() {
        this.transactions = List.of();
        this.transactionsLoading = false;
        this.transactionsFailed = true;
        renderTransactions();
    }

    private void resetTransactions() {
        transactions = List.of();
        transactionsLoading = false;
        transactionsFailed = false;
        transactionPageNumber = 1;
        transactionHasPrevious = false;
        transactionHasMore = false;
        renderTransactions();
    }

    private void render() {
        renderLoyalty();
        renderTransactions();
        content.removeAll();
        content.add(header(), info(), detailTabs);
        content.setFlexGrow(1, detailTabs);
        content.setVisible(true);
        removeAll();
        add(content);
        setFlexGrow(1, content);
    }

    private void renderLoyalty() {
        loyaltyBody.removeAll();
        if (loyaltyProgress.isEmpty() && loyaltyRewards.isEmpty()) {
            Span empty = new Span(Messages.get("customer.loyalty.empty"));
            empty.addClassName("customer-loyalty-empty");
            loyaltyBody.add(empty);
            return;
        }
        if (!loyaltyProgress.isEmpty()) {
            loyaltyBody.add(loyaltySectionTitle(Messages.get("customer.loyalty.progressTitle")));
            loyaltyProgress.forEach(row -> loyaltyBody.add(progressRow(row)));
        }
        if (!loyaltyRewards.isEmpty()) {
            loyaltyBody.add(loyaltySectionTitle(Messages.get("customer.loyalty.vouchersTitle")));
            loyaltyRewards.forEach(row -> loyaltyBody.add(voucherCard(row)));
        }
    }

    private H3 loyaltySectionTitle(String text) {
        H3 title = new H3(text);
        title.addClassName("customer-loyalty-section");
        return title;
    }

    private Div progressRow(LoyaltyProgressDto row) {
        Span name = new Span(row.getCampaignName() == null ? "-" : row.getCampaignName());
        name.addClassName("loyalty-progress-name");

        Span count = new Span(Messages.get("customer.loyalty.progress",
                row.getPaidCount(), row.getThreshold()));
        count.addClassName("loyalty-progress-count");

        Div header = new Div(name, count);
        header.addClassName("loyalty-progress-header");

        int percent = row.getThreshold() <= 0 ? 0
                : (int) Math.min(100, Math.round(row.getPaidCount() * 100.0 / row.getThreshold()));
        Div track = new Div();
        track.addClassName("loyalty-progress-track");
        track.getElement().setAttribute("role", "progressbar");
        track.getElement().setAttribute("aria-valuemin", "0");
        track.getElement().setAttribute("aria-valuemax", String.valueOf(row.getThreshold()));
        track.getElement().setAttribute("aria-valuenow", String.valueOf(row.getPaidCount()));
        track.getElement().setAttribute("aria-label", row.getCampaignName() == null
                ? Messages.get("customer.loyalty.title") : row.getCampaignName());
        Div fill = new Div();
        fill.addClassName("loyalty-progress-fill");
        if (percent >= 100) {
            fill.addClassName("loyalty-progress-fill--complete");
        }
        fill.getStyle().set("width", percent + "%");
        track.add(fill);

        Div progress = new Div(header, track);
        progress.addClassName("loyalty-progress-row");

        if (row.getLastRewardAt() != null) {
            Span lastReward = new Span(Messages.get("customer.loyalty.lastReward",
                    formatLoyaltyDate(row.getLastRewardAt())));
            lastReward.addClassName("loyalty-progress-last");
            progress.add(lastReward);
        }
        return progress;
    }

    private Div voucherCard(LoyaltyRewardDto row) {
        Span code = new Span(row.getCode() == null || row.getCode().isBlank() ? "-" : row.getCode());
        code.addClassName("loyalty-voucher-code");

        Span status = new Span(LoyaltyCampaignRules.statusLabel(row.getStatus()));
        status.addClassName("loyalty-status");
        status.addClassName("loyalty-status-" + LoyaltyCampaignRules.statusKey(row.getStatus()));

        Div header = new Div(code, status);
        header.addClassName("loyalty-voucher-header");

        Span campaign = new Span(row.getCampaignName() == null ? "-" : row.getCampaignName());
        campaign.addClassName("loyalty-voucher-campaign");

        Span value = new Span(LoyaltyCampaignRules.rewardText(
                row.getDiscountType(), row.getDiscountValue()));
        value.addClassName("loyalty-voucher-value");

        Span expiry = new Span(row.getExpiresAt() == null
                ? Messages.get("customer.loyalty.noExpiry")
                : Messages.get("customer.loyalty.expires", formatLoyaltyDate(row.getExpiresAt())));
        expiry.addClassName("loyalty-voucher-expiry");

        Div card = new Div(header, campaign, value, expiry);
        card.addClassName("loyalty-voucher");
        return card;
    }

    private static String formatLoyaltyDate(java.time.Instant instant) {
        return instant == null ? "-"
                : new SimpleDateFormat("dd MMM yyyy").format(Date.from(instant));
    }

    public void setLoyaltyProgress(List<LoyaltyProgressDto> rows) {
        this.loyaltyProgress = rows == null ? List.of() : rows;
        renderLoyalty();
    }

    public void setLoyaltyRewards(List<LoyaltyRewardDto> rows) {
        this.loyaltyRewards = rows == null ? List.of() : rows;
        renderLoyalty();
    }

    private void renderTransactions() {
        transactionBody.removeAll();
        updateTransactionFooter();
        if (transactionsLoading) {
            transactionBody.add(transactionMessage(Messages.get("customer.transactions.loading"), false));
            return;
        }
        if (transactionsFailed) {
            transactionBody.add(transactionMessage(Messages.get("customer.transactions.failed"), true));
            return;
        }
        if (transactions.isEmpty()) {
            transactionBody.add(transactionMessage(Messages.get("customer.transactions.empty"), false));
            return;
        }
        for (CustomerTransactionDto transaction : transactions) {
            transactionBody.add(transactionRow(transaction));
        }
    }

    private void updateTransactionFooter() {
        boolean visible = !transactionsLoading && !transactionsFailed && !transactions.isEmpty();
        transactionFooter.setVisible(visible);
        if (!visible) {
            return;
        }
        transactionPageLabel.setText(Messages.get("customer.transactions.page", transactionPageNumber));
        transactionPrevious.setEnabled(transactionHasPrevious);
        transactionNext.setEnabled(transactionHasMore);
    }

    private Span transactionMessage(String text, boolean failed) {
        Span message = new Span(text);
        message.addClassName("customer-transactions-message");
        if (failed) {
            message.addClassName("customer-transactions-failed");
        }
        return message;
    }

    private Div transactionRow(CustomerTransactionDto transaction) {
        Span order = new Span(transaction.getOrderId() == null ? "-"
                : Messages.get("customer.transactions.order", transaction.getOrderId()));
        order.addClassName("customer-transaction-order");

        Span date = new Span(formatDate(transaction.getPaidAt()));
        date.addClassName("customer-transaction-date");

        Div info = new Div(order, date);
        info.addClassName("customer-transaction-info");

        int itemCount = transaction.getItems() == null ? 0 : transaction.getItems().size();
        Span items = new Span(Messages.get("customer.transactions.items", itemCount));
        items.addClassName("customer-transaction-items");

        Span amount = new Span(UiUtil.rupiah(transaction.getTotalAmount()));
        amount.addClassName("customer-transaction-amount");

        Div row = new Div(info, items, amount);
        row.addClassName("customer-transaction-row");
        return row;
    }

    private void buildEmptyState() {
        empty.removeAll();
        empty.addClassName("customer-detail-empty");
        empty.setSizeFull();
        empty.setPadding(false);
        empty.setSpacing(false);
        empty.setAlignItems(Alignment.CENTER);
        empty.setJustifyContentMode(JustifyContentMode.CENTER);

        Icon icon = VaadinIcon.USER.create();
        icon.addClassName("customer-detail-empty-icon");

        H3 title = new H3(Messages.get("customer.detail.empty.title"));
        title.addClassName("customer-detail-empty-title");

        Paragraph hint = new Paragraph(Messages.get("customer.detail.empty.hint"));
        hint.addClassName("customer-detail-empty-hint");

        empty.add(icon, title, hint);
    }

    private HorizontalLayout header() {
        Div avatar = new Div();
        avatar.addClassName("customer-detail-avatar");
        avatar.setText(CustomerMask.initials(customer.getName()));

        H2 name = new H2(ObjectUtils.isNotEmpty(customer.getName()) ? customer.getName() : "-");
        name.addClassName("customer-detail-name");

        Span phone = new Span(phone());
        phone.addClassName("customer-detail-subtitle");

        VerticalLayout titleBlock = new VerticalLayout(name, phone);
        titleBlock.setPadding(false);
        titleBlock.setSpacing(false);

        HorizontalLayout header = new HorizontalLayout(avatar, titleBlock);
        header.addClassName("customer-detail-header");
        header.setWidthFull();
        header.setAlignItems(Alignment.CENTER);
        header.setFlexGrow(1, titleBlock);
        return header;
    }

    private VerticalLayout info() {
        VerticalLayout info = new VerticalLayout();
        info.addClassName("customer-info-list");
        info.setPadding(false);
        info.setSpacing(false);

        info.add(infoRow(Messages.get(Messages.Keys.LABEL_CUSTOMER_EMAIL), email()));
        info.add(infoRow(Messages.get("label.customer.createdAt"),
                formatDate(customer.getCreatedAt())));
        info.add(infoRow(Messages.get("label.customer.updatedAt"),
                formatDate(customer.getUpdatedAt())));
        return info;
    }

    private Div infoRow(String label, String value) {
        Span name = new Span(label);
        name.addClassName("customer-info-label");

        Span content = new Span(ObjectUtils.isNotEmpty(value) ? value : "-");
        content.addClassName("customer-info-value");

        Div row = new Div(name, content);
        row.addClassName("customer-info-row");
        return row;
    }

    private String phone() {
        if (ObjectUtils.isEmpty(customer.getPhone())) {
            return Messages.get("customer.detail.notSet");
        }
        return customer.getPhone();
    }

    private String email() {
        if (ObjectUtils.isEmpty(customer.getEmail())) {
            return Messages.get("customer.detail.notSet");
        }
        return customer.getEmail();
    }

    private static String formatDate(Date date) {
        return date == null ? "-" : new SimpleDateFormat(DATE_TIME_PATTERN).format(date);
    }
}
