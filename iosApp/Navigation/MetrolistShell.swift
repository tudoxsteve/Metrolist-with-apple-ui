import Shared
import SwiftUI
import UIKit

@available(iOS 26.0, *)
@MainActor
private final class NavigationCoordinator: ObservableObject {
    struct Entry: Hashable {
        let id: String
        let controller: UIViewController
        let grouped: Bool

        static func == (lhs: Self, rhs: Self) -> Bool { lhs.id == rhs.id }
        func hash(into hasher: inout Hasher) { hasher.combine(id) }
    }

    let navigation: IosNavigation
    @Published private(set) var state: IosNavigationState?
    private var entries: [Entry] = []

    init(navigation: IosNavigation) {
        self.navigation = navigation
        navigation.observe { [weak self] state in
            guard let self else { return }
            if state.path != self.entries.map(\.id) {
                // Retain each controller through native transitions, including a cancelled swipe.
                self.entries = state.path.compactMap { id in
                    if let entry = self.entries.first(where: { $0.id == id }) { return entry }
                    return self.navigation.detail(id: id).map {
                        Entry(id: id, controller: $0, grouped: self.navigation.groupedBackground(id: id))
                    }
                }
            }
            self.state = state
        }
    }

    func path(for tab: IosTab) -> Binding<[Entry]> {
        Binding(
            get: { self.state?.selected == tab ? self.entries : [] },
            set: { path in
                guard let state = self.state, state.selected == tab,
                      path.count < state.path.count, self.entries.starts(with: path) else { return }
                self.entries = path
                self.navigation.pop(tab: tab, from: state.path, depth: Int32(path.count))
            }
        )
    }
}

@available(iOS 26.0, *)
private struct ComposeDestination: UIViewControllerRepresentable {
    let make: () -> UIViewController

    func makeUIViewController(context: Context) -> UIViewController { make() }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

@available(iOS 26.0, *)
struct MetrolistShell: View {
    @StateObject private var coordinator: NavigationCoordinator
    @StateObject private var playback: PlayerPresentation
    @State private var tabInset: CGFloat = 0

    init(navigation: IosNavigation) {
        _coordinator = StateObject(wrappedValue: NavigationCoordinator(navigation: navigation))
        _playback = StateObject(wrappedValue: PlayerPresentation(navigation.player))
    }

    var body: some View {
        if let state = coordinator.state {
            GeometryReader { bounds in
                let bottom = bounds.frame(in: .global).maxY + bounds.safeAreaInsets.bottom
                TabView(selection: Binding(
                    get: { coordinator.state?.selected ?? state.selected },
                    set: { coordinator.navigation.select(tab: $0) }
                )) {
                    ForEach(state.tabs, id: \.self) { tab in
                        if let label = state.labels[tab] {
                            Tab(value: tab, role: tab == .search ? .search : nil) {
                                stack(tab, label: label, state: state, bottom: bottom)
                            } label: {
                                Label(label, systemImage: symbol(for: tab))
                            }
                        }
                    }
                }
                .tint(Color(red: 0.98, green: 0.14, blue: 0.26))
                .tabBarMinimizeBehavior(.automatic)
                .accessibilityHidden(playback.snapshot?.expanded == true)
                .overlay(alignment: .bottom) {
                    if let track = playback.snapshot {
                        NativePlayer(
                            state: track, player: playback.player, clock: playback.clock,
                            bottomInset: state.path.isEmpty ? max(0, tabInset - bounds.safeAreaInsets.bottom) : 0
                        )
                    }
                }
            }
            .environment(\.colorScheme, state.dark ? .dark : .light)
        }
    }

    private func symbol(for tab: IosTab) -> String {
        switch tab {
        case .home: "house"
        case .search: "magnifyingglass"
        case .library: "music.note.list"
        default: "questionmark.circle"
        }
    }

    private func stack(_ tab: IosTab, label: String, state: IosNavigationState, bottom: CGFloat) -> some View {
        let navigation = coordinator.navigation
        return NavigationStack(path: coordinator.path(for: tab)) {
            ComposeDestination { navigation.root(tab: tab) }
                .onGeometryChange(for: CGFloat.self) { geometry in
                    // A representable can report the same tab bar in its frame and its safe area.
                    max(geometry.safeAreaInsets.bottom, bottom - geometry.frame(in: .global).maxY)
                } action: { inset in
                    if tab == coordinator.state?.selected {
                        tabInset = inset
                        navigation.updateBottomInset(points: Double(inset))
                    }
                }
                .navigationTitle(label)
                .navigationSubtitle(tab == .home ? state.offline ?? "" : "")
                .navigationBarTitleDisplayMode(.large)
                .toolbar(.visible, for: .navigationBar)
                .toolbar {
                    if tab != .search {
                        ToolbarItemGroup(placement: .topBarTrailing) {
                            if tab == .home {
                                Button(state.shuffleLabel, systemImage: "shuffle", action: navigation.shuffleHome)
                            } else if tab == .library {
                                Button(state.newPlaylistLabel, systemImage: "plus", action: navigation.createPlaylist)
                            }
                            if let title = state.devtoolsLabel {
                                Button(title, systemImage: "gearshape", action: navigation.showDevtools)
                            }
                            if let title = state.listenTogetherLabel {
                                Button(title, systemImage: "person.2", action: navigation.showListenTogether)
                            }
                            Button(action: navigation.showAccount) {
                                if let image = state.accountImage, let url = URL(string: image) {
                                    AsyncImage(url: url) { image in
                                        image.resizable().scaledToFill()
                                    } placeholder: {
                                        Image(systemName: "person.crop.circle")
                                    }
                                    .frame(width: 30, height: 30)
                                    .clipShape(Circle())
                                } else {
                                    Image(systemName: "person.crop.circle")
                                }
                            }
                            .accessibilityLabel(state.accountLabel)
                        }
                    }
                }
                .navigationDestination(for: NavigationCoordinator.Entry.self) { entry in
                    // Detail headers own selection, nested Back and their contextual actions.
                    ComposeDestination { entry.controller }
                        .background(Color(uiColor: entry.grouped ? .systemGroupedBackground : .systemBackground).ignoresSafeArea())
                        .toolbar(.hidden, for: .navigationBar, .tabBar)
                }
        }
    }
}
