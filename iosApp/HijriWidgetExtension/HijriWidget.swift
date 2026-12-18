import WidgetKit
import SwiftUI
import ComposeApp

struct HijriWidgetEntry: TimelineEntry {
    let date: Date
    let snapshot: IosWidgetSnapshot
}

struct HijriTimelineProvider: TimelineProvider {
    func placeholder(in context: Context) -> HijriWidgetEntry {
        HijriWidgetEntry(
            date: Date(),
            snapshot: IosWidgetSnapshot(
                hasDate: true,
                arabicMonth: "رجب",
                arabicDay: "١٥",
                hijriMonthDay: "Rajab 15",
                hijriYear: "1447 A.H",
                needsConfirmation: false,
                nextSunsetEpochSeconds: nil
            )
        )
    }

    func getSnapshot(in context: Context, completion: @escaping (HijriWidgetEntry) -> Void) {
        let now = Date()
        let snapshot = IosWidgetBridge.shared.snapshotAt(epochSeconds: now.timeIntervalSince1970)
        completion(HijriWidgetEntry(date: now, snapshot: snapshot))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<HijriWidgetEntry>) -> Void) {
        let now = Date()
        let currentSnapshot = IosWidgetBridge.shared.snapshotAt(epochSeconds: now.timeIntervalSince1970)
        var entries: [HijriWidgetEntry] = [
            HijriWidgetEntry(date: now, snapshot: currentSnapshot)
        ]

        // Schedule next Gregorian midnight entry and next sunset entry so widget stays accurate.
        let calendar = Calendar.current
        if let tomorrowMidnight = calendar.nextDate(
            after: now,
            matching: DateComponents(hour: 0, minute: 0, second: 5),
            matchingPolicy: .nextTime
        ) {
            let midnightSnapshot = IosWidgetBridge.shared.snapshotAt(
                epochSeconds: tomorrowMidnight.timeIntervalSince1970
            )
            entries.append(HijriWidgetEntry(date: tomorrowMidnight, snapshot: midnightSnapshot))
        }

        if let nextSunsetSeconds = currentSnapshot.nextSunsetEpochSeconds?.doubleValue {
            let sunsetDate = Date(timeIntervalSince1970: nextSunsetSeconds)
            if sunsetDate > now {
                let sunsetSnapshot = IosWidgetBridge.shared.snapshotAt(
                    epochSeconds: nextSunsetSeconds + 1.0
                )
                entries.append(HijriWidgetEntry(date: sunsetDate, snapshot: sunsetSnapshot))
            }
        }

        entries.sort { $0.date < $1.date }
        let reloadDate = entries.last?.date ?? calendar.date(byAdding: .hour, value: 6, to: now) ?? now
        completion(Timeline(entries: entries, policy: .after(reloadDate)))
    }
}

struct HijriWidgetEntryView: View {
    @Environment(\.widgetFamily) var family
    var entry: HijriTimelineProvider.Entry

    private let creamBg = Color(red: 0.992, green: 0.965, blue: 0.890)
    private let goldBorder = Color(red: 0.890, green: 0.827, blue: 0.627)
    private let goldText = Color(red: 0.722, green: 0.525, blue: 0.043)
    private let darkInk = Color(red: 0.231, green: 0.184, blue: 0.118)
    private let emeraldInk = Color(red: 0.082, green: 0.235, blue: 0.176)
    private let goldBadge = Color(red: 0.773, green: 0.624, blue: 0.306)

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(creamBg)
                .overlay(
                    RoundedRectangle(cornerRadius: 20, style: .continuous)
                        .stroke(goldBorder, lineWidth: 1.5)
                )

            if family == .systemSmall {
                smallLayout
            } else {
                mediumLayout
            }
        }
        .containerBackground(creamBg, for: .widget)
    }

    private var smallLayout: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .top) {
                Image(systemName: "moon.stars.fill")
                    .font(.title3)
                    .foregroundColor(goldText)
                Spacer()
                VStack(alignment: .trailing, spacing: 0) {
                    Text(entry.snapshot.arabicMonth)
                        .font(.system(size: 14, weight: .bold))
                        .foregroundColor(goldText)
                        .lineLimit(1)
                    Text(entry.snapshot.arabicDay)
                        .font(.system(size: 20, weight: .bold))
                        .foregroundColor(darkInk)
                }
            }

            Spacer()

            if entry.snapshot.hasDate {
                if entry.snapshot.needsConfirmation {
                    Text("Confirm moon")
                        .font(.system(size: 10, weight: .bold))
                        .foregroundColor(emeraldInk)
                        .padding(.horizontal, 7)
                        .padding(.vertical, 2)
                        .background(goldBadge)
                        .clipShape(Capsule())
                }
                Text(entry.snapshot.hijriMonthDay)
                    .font(.system(size: 14, weight: .bold))
                    .foregroundColor(darkInk)
                    .lineLimit(1)
                Text(formattedGregorian(compact: true))
                    .font(.system(size: 11))
                    .foregroundColor(darkInk.opacity(0.8))
                    .lineLimit(1)
            } else {
                Text("Set a date in the app")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundColor(darkInk)
            }
        }
        .padding(12)
    }

    private var mediumLayout: some View {
        VStack(spacing: 6) {
            HStack(alignment: .top) {
                HStack(spacing: 8) {
                    Image("WidgetLogo")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 32, height: 32)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                    if entry.snapshot.needsConfirmation {
                        Text("Confirm moon")
                            .font(.system(size: 11, weight: .bold))
                            .foregroundColor(emeraldInk)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 3)
                            .background(goldBadge)
                            .clipShape(Capsule())
                    }
                }
                Spacer()
                VStack(alignment: .trailing, spacing: 0) {
                    Text(entry.snapshot.arabicMonth)
                        .font(.system(size: 17, weight: .bold))
                        .foregroundColor(goldText)
                        .lineLimit(1)
                    Text(entry.snapshot.arabicDay)
                        .font(.system(size: 22, weight: .bold))
                        .foregroundColor(darkInk)
                }
            }

            Text("Today's Date is:")
                .font(.system(size: 13, weight: .semibold))
                .foregroundColor(goldText)

            if entry.snapshot.hasDate {
                HStack(spacing: 0) {
                    Text(formattedGregorian(compact: false))
                        .font(.system(size: 13))
                        .foregroundColor(darkInk)
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                        .frame(maxWidth: .infinity)

                    Divider()
                        .frame(height: 24)
                        .overlay(goldBorder)

                    Text(entry.snapshot.hijriMonthDay)
                        .font(.system(size: 14, weight: .bold))
                        .foregroundColor(darkInk)
                        .multilineTextAlignment(.center)
                        .lineLimit(2)
                        .frame(maxWidth: .infinity)

                    Divider()
                        .frame(height: 24)
                        .overlay(goldBorder)

                    Text(entry.snapshot.hijriYear)
                        .font(.system(size: 13))
                        .foregroundColor(darkInk)
                        .lineLimit(1)
                        .frame(maxWidth: .infinity)
                }
            } else {
                Spacer()
                Text("Set a date in the app")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(darkInk)
                Spacer()
            }
        }
        .padding(14)
    }

    private func formattedGregorian(compact: Bool) -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale.current
        formatter.dateFormat = compact ? "MMM d, yy" : "MMM dd, yyyy"
        return formatter.string(from: entry.date)
    }
}

@main
struct HijriWidget: Widget {
    let kind: String = "HijriWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: HijriTimelineProvider()) { entry in
            HijriWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Hijri Calendar")
        .description("Displays the current Hijri and Gregorian dates with sunset updates.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}
