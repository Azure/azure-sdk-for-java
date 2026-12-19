# Choose an owner

Trace public overloads to the first layer with enough context to decide.
An options object shared across modes often cannot make a mode-specific
decision at setter time. Prefer an existing common path. If the behavior
spans modules, check dependency direction and supported versions before
introducing a common internal helper. Do not add public API solely for reuse.
