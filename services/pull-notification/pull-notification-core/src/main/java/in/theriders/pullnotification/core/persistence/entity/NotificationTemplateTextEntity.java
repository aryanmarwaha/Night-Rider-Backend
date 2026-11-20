package in.theriders.pullnotification.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A template's wording in one language. Title, body and action label may contain {placeholders}. */
@Entity
@Table(name = "pull_notification_template_texts",
        uniqueConstraints = @UniqueConstraint(name = "uk_pull_notification_text_locale", columnNames = {"template_id", "locale"}))
@Getter
@Setter
@NoArgsConstructor
public class NotificationTemplateTextEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id", nullable = false, updatable = false)
    private NotificationTemplateEntity template;

    /** Language tag, lower-case: en, hi, … */
    @Column(name = "locale", nullable = false, length = 10)
    private String locale;

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "body", nullable = false, length = 500)
    private String body;

    @Column(name = "action_label", length = 40)
    private String actionLabel;

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof NotificationTemplateTextEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
