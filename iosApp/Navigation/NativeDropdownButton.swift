import Shared
import UIKit

/// A native menu anchored at the Compose control that requested it.
@available(iOS 26.0, *)
final class NativeDropdownButton: UIButton {
    private var request: IosDropdown?
    private var opened = false

    init(menu request: IosDropdown) {
        self.request = request
        super.init(frame: .zero)
        isAccessibilityElement = false
        showsMenuAsPrimaryAction = true
        menu = UIMenu(children: request.items.enumerated().map { index, item in
            let action = UIAction(
                title: item.title, attributes: item.enabled ? [] : .disabled,
                state: item.selected ? .on : .off
            ) { [weak self] _ in
                guard let self, let request = self.request else { return }
                self.request = nil
                request.select(index: Int32(index))
            }
            action.subtitle = item.subtitle
            return action
        })
    }

    required init?(coder: NSCoder) { nil }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard window != nil, !opened else { return }
        opened = true
        DispatchQueue.main.async { [weak self] in
            guard let self, let window = self.window else { return }
            window.endEditing(true)
            self.performPrimaryAction()
        }
    }

    override func contextMenuInteraction(
        _ interaction: UIContextMenuInteraction, willDisplayMenuFor configuration: UIContextMenuConfiguration,
        animator: UIContextMenuInteractionAnimating?
    ) {
        super.contextMenuInteraction(interaction, willDisplayMenuFor: configuration, animator: animator)
        // Compose can reclaim text input focus during UIKit's menu animation.
        window?.endEditing(true)
        animator?.addCompletion { [weak self] in
            self?.window?.endEditing(true)
        }
    }

    override func contextMenuInteraction(
        _ interaction: UIContextMenuInteraction, willEndFor configuration: UIContextMenuConfiguration,
        animator: UIContextMenuInteractionAnimating?
    ) {
        super.contextMenuInteraction(interaction, willEndFor: configuration, animator: animator)
        let finish: @MainActor @Sendable () -> Void = { [weak self] in
            self?.request?.cancel()
            self?.request = nil
        }
        if let animator { animator.addCompletion(finish) } else { DispatchQueue.main.async(execute: finish) }
    }
}
