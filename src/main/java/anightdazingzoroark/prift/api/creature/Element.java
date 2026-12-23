package anightdazingzoroark.prift.api.creature;

import net.minecraft.client.resources.I18n;
import org.jetbrains.annotations.NotNull;

import java.util.AbstractSet;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;

/**
 * should be obvious to explain lol
 * */
public enum Element {
    //no resistances nor super effectivenesses lol
    NEUTRAL(
            0xFFFFFF,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.DARK);
                }
            },
            Set.of(),
            Set.of()
    ),
    //Fire cannot burn itself; gusts feed flames.
    FIRE(0xFA5700,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.WATER, Element.EARTH, Element.WIND);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.GRASS, Element.ICE, Element.LIGHT);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.FIRE);
                }
            }
    ),
    WATER(0x5D7FE5,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.ELECTRIC, Element.GRASS);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.FIRE, Element.ICE);
                }
            },
            Set.of()
    ),
    ELECTRIC(0xE5E833,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.EARTH);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.ELECTRIC);
                }
            },
            Set.of()
    ),
    ICE(0x26D8E0,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.FIRE, Element.STEEL, Element.SONIC, Element.GUARD);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.ICE);
                }
            },
            Set.of()
    ),
    //like dragon element from MH, or the dragon type from pokemon
    MESOZOIC(0xDB216A,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.ICE, Element.MESOZOIC, Element.LIGHT);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.NEUTRAL, Element.GUARD, Element.FIRE, Element.WATER, Element.ELECTRIC, Element.GRASS);
                }
            },
            Set.of()
    ),
    //loud sounds
    SONIC(0x21956E,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.WIND);
                }
            },
            Set.of(),
            Set.of()
    ),
    EARTH(0x714E2F,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.WATER, Element.GRASS, Element.ICE, Element.STEEL);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.NEUTRAL, Element.POISON, Element.SONIC, Element.FIRE, Element.WIND, Element.GUARD);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.ELECTRIC);
                }
            }
    ),
    GRASS(0x27B319,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.FIRE, Element.ICE, Element.POISON);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.WATER, Element.ELECTRIC, Element.EARTH, Element.LIGHT);
                }
            },
            Set.of()
    ),
    WIND(0x898F96,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.ELECTRIC, Element.ICE);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.POISON, Element.SONIC);
                }
            },
            Set.of()
    ),
    POISON(0x068630,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.EARTH, Element.WIND);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.GRASS, Element.LIGHT, Element.GUARD);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.POISON);
                }
            }
    ),
    //"evil" or "death" or anything dark, like a dark or ghost type pokemon
    //Light and darkness counter one another.
    DARK(0x473E68,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.LIGHT, Element.GUARD);
                }
            },
            Set.of(),
            Set.of()
    ),
    //bright lights, or the concept of "fairies" and "good" basically
    //todo: rename to aura type which should fit more
    LIGHT(0xE216FC,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.FIRE, Element.STEEL, Element.POISON);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.MESOZOIC, Element.GUARD);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.DARK);
                }
            }
    ),
    STEEL(0xCDC7DC,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.FIRE, Element.GUARD);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.NEUTRAL, Element.ICE, Element.GRASS, Element.WIND, Element.MESOZOIC, Element.SONIC, Element.STEEL, Element.EARTH);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.POISON, Element.LIGHT);
                }
            }
    ),
    //this type has mostly status moves, but creatures can be of this type
    //basically something like defense
    GUARD(0xCC7627,
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.SONIC, Element.POISON, Element.LIGHT);
                }
            },
            new DeferredElementSet() {
                @Override
                @NotNull
                protected Set<Element> elements() {
                    return Set.of(Element.NEUTRAL, Element.STEEL, Element.WIND, Element.GUARD);
                }
            },
            Set.of()
    );

    public final int color;
    @NotNull
    private final Set<Element> weaknesses;
    @NotNull
    private final Set<Element> resistances;
    @NotNull
    private final Set<Element> immunities;

    Element(
            int color,
            @NotNull Set<Element> weaknesses,
            @NotNull Set<Element> resistances,
            @NotNull Set<Element> immunities
    ) {
        this.color = color;
        this.weaknesses = Collections.unmodifiableSet(weaknesses);
        this.resistances = Collections.unmodifiableSet(resistances);
        this.immunities = Collections.unmodifiableSet(immunities);
    }

    public double damageMultiplierFromAttackElement(@NotNull Element attackElement) {
        if (this.weaknesses.contains(attackElement)) return 2D;
        else if (this.resistances.contains(attackElement)) return 0.5D;
        else if (this.immunities.contains(attackElement)) return 0D;
        return 1;
    }

    @NotNull
    public String getTranslatedName() {
        return I18n.format("move.creature.element." + this.name().toLowerCase());
    }

    /**
     * Resolves enum references when a matchup is queried, after enum construction has completed.
     */
    private abstract static class DeferredElementSet extends AbstractSet<Element> {
        @NotNull
        protected abstract Set<Element> elements();

        @Override
        @NotNull
        public Iterator<Element> iterator() {
            return this.elements().iterator();
        }

        @Override
        public int size() {
            return this.elements().size();
        }
    }
}
