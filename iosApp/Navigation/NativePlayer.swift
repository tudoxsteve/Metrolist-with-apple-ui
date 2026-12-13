import Shared
import SwiftUI
import UIKit

@MainActor
final class PlaybackClock: ObservableObject {
    @Published var milliseconds: Int64 = 0
}

@MainActor
final class PlayerPresentation: ObservableObject {
    let player: IosPlayer
    let clock = PlaybackClock()
    @Published private(set) var snapshot: IosPlayerState?

    init(_ player: IosPlayer) {
        self.player = player
        player.observe(update: { [weak self] state in
            self?.snapshot = state
        }, progress: { [weak self] time in
            self?.clock.milliseconds = time.int64Value
        })
    }
}

private struct Cover: View {
    let source: String?
    var radius: CGFloat = 10

    var body: some View {
        AsyncImage(url: source.flatMap(URL.init(string:)), transaction: Transaction(animation: .easeInOut)) { phase in
            if let image = phase.image {
                image.resizable().scaledToFill()
            } else {
                Rectangle().fill(.quaternary)
                    .overlay { Image(systemName: "music.note").foregroundStyle(.secondary) }
            }
        }
        .frame(minWidth: 0, maxWidth: .infinity, minHeight: 0, maxHeight: .infinity)
        .clipShape(.rect(cornerRadius: radius))
        .accessibilityHidden(true)
    }
}

@available(iOS 26.0, *)
struct NativePlayer: View {
    let state: IosPlayerState
    let player: IosPlayer
    let clock: PlaybackClock
    let bottomInset: CGFloat
    @Namespace private var movement
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @GestureState private var drag: CGFloat = 0

    private var labels: IosPlaybackLabels { state.labels }
    private var artists: String { state.artists.map(\.name).joined(separator: ", ") }
    private var showingPanel: Bool { state.lyricsVisible || state.queueVisible }
    private var spring: Animation { reduceMotion ? .easeOut(duration: 0.16) : .spring(duration: 0.46, bounce: 0.08) }

    var body: some View {
        ZStack(alignment: .bottom) {
            if state.expanded {
                expandedPlayer
                    .offset(y: drag)
                    .transition(reduceMotion ? .opacity : .move(edge: .bottom).combined(with: .opacity))
                    .accessibilityAddTraits(.isModal)
            } else {
                miniPlayer
                    .padding(.horizontal, 13)
                    .padding(.bottom, bottomInset + 6)
                    .transition(.opacity)
            }
        }
        .animation(spring, value: state.expanded)
        .animation(spring, value: showingPanel)
        .animation(spring, value: state.playing)
        .buttonStyle(.plain)
    }

    private func artwork(_ side: CGFloat, radius: CGFloat) -> some View {
        Cover(source: state.artwork, radius: radius)
            .frame(width: side, height: side)
            .id(state.id)
            .transition(.opacity)
            .animation(.easeInOut(duration: 0.32), value: state.id)
            .matchedGeometryEffect(id: "cover", in: movement, properties: reduceMotion ? [] : .frame)
    }

    private func symbol(_ name: String, _ label: String, size: CGFloat = 21,
                        active: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: name)
                .font(.system(size: size, weight: .medium))
                .contentTransition(.symbolEffect(.replace))
                .frame(minWidth: 44, minHeight: 44)
                .background(active ? Color.white.opacity(0.22) : .clear, in: .rect(cornerRadius: 12))
                .contentShape(Rectangle())
        }
        .accessibilityLabel(Text(verbatim: label))
        .accessibilityAddTraits(active ? .isSelected : [])
    }

    @ViewBuilder private func playButton(size: CGFloat) -> some View {
        if state.loading {
            ProgressView().frame(width: 44, height: 44)
        } else {
            symbol(state.playing ? "pause.fill" : "play.fill", state.playing ? labels.pauseLabel : labels.playLabel,
                   size: size, action: player.playPause)
                .disabled(state.locked)
        }
    }

    private var miniPlayer: some View {
        HStack(spacing: 0) {
            Button { player.show(expanded: true) } label: {
                HStack(spacing: 11) {
                    artwork(42, radius: 8).shadow(color: .black.opacity(0.16), radius: 3, y: 2)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(verbatim: state.title).font(.subheadline.weight(.semibold))
                        if !artists.isEmpty { Text(verbatim: artists).font(.caption).foregroundStyle(.secondary) }
                    }
                    .lineLimit(1)
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .contentShape(Rectangle())
            }
            .accessibilityHint(Text(verbatim: labels.nowPlayingLabel))
            playButton(size: 22)
            symbol("forward.fill", labels.nextLabel, size: 20, action: player.next)
                .disabled(!state.canSkipNext || state.locked)
        }
        .padding(.horizontal, 10)
        .frame(height: 58)
        .background(.regularMaterial, in: .rect(cornerRadius: 23))
        .overlay { RoundedRectangle(cornerRadius: 23).stroke(.primary.opacity(0.08), lineWidth: 0.5) }
        .shadow(color: .black.opacity(0.14), radius: 9, y: 3)
        .simultaneousGesture(DragGesture(minimumDistance: 15).onEnded { gesture in
            if gesture.translation.height < -26 { player.show(expanded: true) }
        })
        .contextMenu {
            Button(state.liked ? labels.unlikeLabel : labels.actionLikeLabel,
                   systemImage: state.liked ? "star.slash" : "star", action: player.like)
            Button(labels.moreOptionsLabel, systemImage: "ellipsis", action: player.songMenu)
        }
    }

    private var collapseGesture: some Gesture {
        DragGesture(minimumDistance: 14)
            .updating($drag) { value, offset, _ in
                if abs(value.translation.width) < value.translation.height { offset = value.translation.height }
            }
            .onEnded { value in
                if value.translation.height > 40 && value.predictedEndTranslation.height > 135 {
                    player.show(expanded: false)
                }
            }
    }

    private var backdrop: some View {
        GeometryReader { proxy in
            ZStack {
                Color(white: 0.14)
                if let source = state.artwork, let url = URL(string: source) {
                    AsyncImage(url: url) { image in
                        image.resizable().scaledToFill()
                            .frame(width: proxy.size.width, height: proxy.size.height)
                            .scaleEffect(1.4).blur(radius: 65).saturation(1.45)
                    } placeholder: { Color.clear }
                    .id(state.id)
                    .transition(.opacity)
                }
                LinearGradient(colors: [.black.opacity(0.26), .black.opacity(0.60)],
                               startPoint: .top, endPoint: .bottom)
            }
            .animation(.easeInOut(duration: 0.64), value: state.id)
            .clipped()
        }
        .accessibilityHidden(true)
        .ignoresSafeArea()
    }

    private var expandedPlayer: some View {
        GeometryReader { proxy in
            let wide = proxy.size.width > proxy.size.height * 1.2
            let small = proxy.size.height < 680
            VStack(spacing: 0) {
                Button { player.show(expanded: false) } label: {
                    Capsule().fill(.white.opacity(0.55)).frame(width: 42, height: 5)
                        .frame(maxWidth: .infinity).frame(height: 36).contentShape(Rectangle())
                }
                .accessibilityLabel(Text(verbatim: labels.collapseLabel))
                .simultaneousGesture(collapseGesture)
                if wide {
                    HStack(spacing: 30) {
                        stage
                        controls(compact: true)
                    }
                } else {
                    VStack(spacing: small ? 10 : 22) {
                        stage
                        controls(compact: small)
                    }
                }
            }
            .padding(.horizontal, wide ? 20 : 28)
            .padding(.bottom, wide ? 4 : 12)
            .frame(maxWidth: 960, maxHeight: .infinity)
            .frame(maxWidth: .infinity)
        }
        .background(backdrop)
        .foregroundStyle(.white)
        .tint(.white)
        .environment(\.colorScheme, .dark)
    }

    @ViewBuilder private var stage: some View {
        if state.lyricsVisible {
            TimedLyrics(state: state, lines: state.lines, player: player, clock: clock)
        } else if state.queueVisible {
            SongQueue(state: state, player: player)
        } else {
            GeometryReader { proxy in
                let side = max(1, min(proxy.size.width, proxy.size.height - 10))
                artwork(side, radius: 14)
                    .shadow(color: .black.opacity(0.35), radius: state.playing ? 20 : 10, y: 10)
                    .scaleEffect(state.playing || reduceMotion ? 1 : 0.84)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .contentShape(Rectangle())
                    .gesture(collapseGesture)
            }
        }
    }

    @ViewBuilder private var artistButton: some View {
        let linked = state.artists.filter { !($0.id ?? "").isEmpty }
        if linked.count > 1 {
            Menu {
                ForEach(Array(linked.enumerated()), id: \.offset) { _, artist in
                    if let id = artist.id {
                        Button(artist.name) { player.artist(id: id, name: artist.name) }
                    }
                }
            } label: { Text(verbatim: artists) }
        } else if let artist = linked.first, let id = artist.id {
            Button(artists) { player.artist(id: id, name: artist.name) }
        } else {
            Text(verbatim: artists)
        }
    }

    private func controls(compact: Bool) -> some View {
        VStack(spacing: compact ? 5 : 15) {
            HStack(spacing: 6) {
                if showingPanel { artwork(48, radius: 7).padding(.trailing, 6) }
                VStack(alignment: .leading, spacing: 2) {
                    Text(verbatim: state.title).font(.title3.bold())
                    artistButton.font(.body).foregroundStyle(.white.opacity(0.78))
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .lineLimit(1)
                .simultaneousGesture(collapseGesture)
                symbol(state.liked ? "star.fill" : "star", state.liked ? labels.unlikeLabel : labels.actionLikeLabel,
                       size: 18, action: player.like)
                symbol("ellipsis", labels.moreOptionsLabel, size: 19, action: player.songMenu)
                    .background(.white.opacity(0.16), in: Circle()).scaleEffect(0.82)
            }
            if state.failed {
                Text(verbatim: labels.playbackErrorNoPlayableStreamLabel).font(.caption)
            }
            PlaybackProgress(state: state, player: player, clock: clock).id(state.id)
            HStack {
                Spacer()
                symbol("backward.fill", labels.previousLabel, size: compact ? 26 : 32, action: player.previous)
                Spacer()
                playButton(size: compact ? 36 : 46)
                Spacer()
                symbol("forward.fill", labels.nextLabel, size: compact ? 26 : 32, action: player.next)
                    .disabled(!state.canSkipNext)
                Spacer()
            }
            .disabled(state.locked)
            .frame(height: compact ? 46 : 70)
            HStack(spacing: 12) {
                Image(systemName: "speaker.fill")
                Slider(value: Binding(get: { Double(state.volume) }, set: { player.setVolume(level: Float($0)) }))
                    .accessibilityLabel(Text(verbatim: labels.volumeLabel))
                    .disabled(state.locked)
                Image(systemName: "speaker.wave.3.fill")
            }
            .font(.caption).foregroundStyle(.white.opacity(0.8))
            HStack(spacing: 0) {
                symbol("quote.bubble", labels.lyricsLabel, active: state.lyricsVisible) {
                    player.lyrics(visible: !state.lyricsVisible)
                }
                Spacer()
                symbol("shuffle", labels.shuffleLabel, active: state.shuffled, action: player.shuffle).disabled(state.locked)
                Spacer()
                symbol(state.repeatMode == 1 ? "repeat.1" : "repeat", labels.repeatLabel,
                       active: state.repeatMode != 0, action: player.cycleRepeat).disabled(state.locked)
                Spacer()
                symbol("list.bullet", labels.queueLabel, active: state.queueVisible) {
                    player.queue(visible: !state.queueVisible)
                }
            }
        }
    }
}

@available(iOS 26.0, *)
private struct SeekSlider: UIViewRepresentable {
    let fraction: Double
    let enabled: Bool
    let title: String
    let elapsed: String
    let preview: (Double?) -> Void
    let commit: (Float) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> UISlider {
        let slider = UISlider()
        slider.minimumTrackTintColor = .white
        slider.maximumTrackTintColor = .white.withAlphaComponent(0.25)
        slider.setContentHuggingPriority(.defaultLow, for: .horizontal)
        let coordinator = context.coordinator
        slider.addGestureRecognizer(UITapGestureRecognizer(target: coordinator, action: #selector(Coordinator.jump)))
        slider.addTarget(coordinator, action: #selector(Coordinator.begin), for: .touchDown)
        slider.addTarget(coordinator, action: #selector(Coordinator.change), for: .valueChanged)
        slider.addTarget(coordinator, action: #selector(Coordinator.end), for: [.touchUpInside, .touchUpOutside])
        slider.addTarget(coordinator, action: #selector(Coordinator.cancel), for: .touchCancel)
        return slider
    }

    func updateUIView(_ slider: UISlider, context: Context) {
        context.coordinator.control = self
        slider.isEnabled = enabled
        slider.accessibilityLabel = title
        slider.accessibilityValue = elapsed
        if !slider.isTracking { slider.value = Float(fraction) }
    }

    @MainActor final class Coordinator: NSObject {
        var control: SeekSlider
        private var dragging = false

        init(_ control: SeekSlider) { self.control = control }

        @objc func jump(_ gesture: UITapGestureRecognizer) {
            guard let slider = gesture.view as? UISlider, slider.isEnabled else { return }
            let track = slider.trackRect(forBounds: slider.bounds)
            let start = slider.thumbRect(forBounds: slider.bounds, trackRect: track, value: 0).midX
            let end = slider.thumbRect(forBounds: slider.bounds, trackRect: track, value: 1).midX
            guard start != end else { return }
            let position = (gesture.location(in: slider).x - start) / (end - start)
            cancel()
            control.commit(Float(min(1, max(0, position))))
        }

        @objc func begin() { dragging = true }

        @objc func change(_ slider: UISlider) {
            if dragging {
                control.preview(Double(slider.value))
            } else {
                // VoiceOver adjustments have no touch-down or touch-up events.
                control.commit(slider.value)
            }
        }

        @objc func end(_ slider: UISlider) {
            guard dragging else { return }
            cancel()
            control.commit(slider.value)
        }

        @objc func cancel() {
            dragging = false
            control.preview(nil)
        }
    }
}

@available(iOS 26.0, *)
private struct PlaybackProgress: View {
    let state: IosPlayerState
    let player: IosPlayer
    @ObservedObject var clock: PlaybackClock
    @State private var scrub: Double?

    private var fraction: Double {
        scrub ?? min(1, max(0, Double(clock.milliseconds) / Double(max(1, state.duration))))
    }

    private func time(_ milliseconds: Int64) -> String {
        let seconds = max(0, milliseconds) / 1000
        return Duration.seconds(seconds).formatted(.time(pattern: seconds < 3600 ? .minuteSecond : .hourMinuteSecond))
    }

    var body: some View {
        let displayed = scrub.map { Int64(Double(state.duration) * $0) } ?? clock.milliseconds
        VStack(spacing: 0) {
            SeekSlider(
                fraction: fraction, enabled: state.duration > 0 && !state.locked,
                title: state.title, elapsed: time(displayed), preview: { scrub = $0 },
                commit: { player.seek(fraction: $0, duration: state.duration, id: state.id) }
            )
            .frame(height: 34)
            HStack {
                Text(verbatim: time(displayed))
                Spacer()
                if state.duration > 0 { Text(verbatim: "−" + time(state.duration - displayed)) }
            }
            .font(.caption.monospacedDigit()).foregroundStyle(.white.opacity(0.78))
        }
    }
}

@available(iOS 26.0, *)
private struct TimedLyrics: View {
    let state: IosPlayerState
    let lines: [IosLyricLine]
    let player: IosPlayer
    @ObservedObject var clock: PlaybackClock
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var browsing = false

    private var current: Int? {
        guard state.timed else { return nil }
        let position = clock.milliseconds
        return lines.lastIndex { $0.time <= position }
    }

    var body: some View {
        let activeLine = current
        let canSeek = state.lyricsClickToSeek && state.timed && !state.locked && state.duration > 0
        if lines.isEmpty {
            Group {
                if state.lyricsLoading {
                    ProgressView().tint(.white)
                } else {
                    Text(verbatim: state.labels.lyricsNotFoundLabel).font(.title3.weight(.semibold))
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 24) {
                        ForEach(lines.indices, id: \.self) { index in
                            let line = lines[index]
                            Button {
                                guard canSeek else { return }
                                // The shared seek API truncates fractional milliseconds. Keep the selected line active.
                                let fraction = Float(Double(line.time) / Double(state.duration))
                                let seek = Double(fraction) * Double(state.duration) < Double(line.time) ? fraction.nextUp : fraction
                                player.seek(fraction: seek, duration: state.duration, id: state.id)
                            } label: {
                                VStack(alignment: .leading, spacing: 5) {
                                    Text(verbatim: line.text).font(.title.bold())
                                    if let translation = line.translation {
                                        Text(verbatim: translation).font(.headline)
                                    }
                                }
                                .foregroundStyle(.white.opacity(!state.timed || index == activeLine ? 1 : 0.52))
                                .multilineTextAlignment(.leading)
                                .frame(maxWidth: .infinity, alignment: .leading)
                            }
                            .allowsHitTesting(canSeek)
                            .accessibilityRespondsToUserInteraction(canSeek)
                            .id(index)
                        }
                    }
                    .padding(.vertical, 24)
                }
                .scrollIndicators(.hidden)
                .onScrollPhaseChange { _, phase in browsing = phase.isScrolling && phase != .animating }
                .onChange(of: activeLine, initial: true) { _, index in
                    guard state.lyricsAutoScroll, let index, !browsing else { return }
                    withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.36)) {
                        proxy.scrollTo(index, anchor: .center)
                    }
                }
            }
        }
    }
}

@available(iOS 26.0, *)
private struct SongQueue: View {
    let state: IosPlayerState
    let player: IosPlayer

    var body: some View {
        let rows = state.queue
        let current = Int(state.queueIndex)
        VStack(alignment: .leading, spacing: 8) {
            Text(verbatim: state.labels.queueLabel).font(.title2.bold())
            ScrollViewReader { proxy in
                List {
                    ForEach(Array(rows.enumerated()), id: \.element.key) { index, item in
                        HStack(spacing: 12) {
                            Button { player.playEntry(key: item.key) } label: {
                                HStack(spacing: 12) {
                                    Cover(source: item.artwork, radius: 6).frame(width: 46, height: 46)
                                        .overlay {
                                            if index == current {
                                                Image(systemName: state.playing ? "waveform" : "pause.fill")
                                                    .padding(6).background(.black.opacity(0.5), in: Circle())
                                            }
                                        }
                                    VStack(alignment: .leading, spacing: 3) {
                                        Text(verbatim: item.title).font(.body.weight(.medium))
                                        Text(verbatim: item.artist).font(.subheadline).foregroundStyle(.secondary)
                                    }
                                    .lineLimit(1)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                }
                                .contentShape(Rectangle())
                            }
                            .disabled(state.locked)
                            .accessibilityAddTraits(index == current ? .isSelected : [])
                            .accessibilityHint(Text(verbatim: state.labels.upNextLabel), isEnabled: index == current + 1)
                            Button { player.queueMenu(key: item.key) } label: {
                                Image(systemName: "ellipsis").frame(width: 44, height: 44).contentShape(Rectangle())
                            }
                            .accessibilityLabel(Text(verbatim: state.labels.moreOptionsLabel))
                        }
                        .buttonStyle(.plain)
                        .listRowInsets(EdgeInsets(top: 5, leading: 0, bottom: 5, trailing: 0))
                        .listRowBackground(Color.clear)
                        .moveDisabled(item.suggested || state.locked)
                        .swipeActions {
                            if !state.locked && !item.suggested && index != current {
                                Button(role: .destructive) { player.removeEntry(key: item.key) } label: {
                                    Label(state.labels.removeFromQueueLabel, systemImage: "minus.circle")
                                }
                            }
                        }
                        .id(item.key)
                    }
                    .onMove { offsets, target in
                        guard !state.locked, let source = offsets.first else { return }
                        let destination = target > source ? target - 1 : target
                        guard rows.indices.contains(destination), !rows[destination].suggested else { return }
                        player.moveEntry(key: rows[source].key, destination: rows[destination].key)
                    }
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
                .onChange(of: current, initial: true) { _, index in
                    if rows.indices.contains(index) { proxy.scrollTo(rows[index].key, anchor: .top) }
                }
            }
        }
    }
}
