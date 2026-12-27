package com.github.spynets.speler.ecs;

import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.github.spynets.speler.SerializableComponent;
import com.github.spynets.speler.ecs.systems.UpdateSystem;
import com.github.spynets.speler.ecs.components.ParentComponent;
import com.github.spynets.speler.ecs.listeners.EntityListener;


// TODO add a check for components to see if its and instance of Component interface


public class ECS implements SerializableComponent {
    public Map<UUID, Map<Class<?>, Component>> components = new HashMap<>();
    public List<UUID> entities = new ArrayList<>();
    public List<UpdateSystem> updateSystems = new LinkedList<>();
    public List<EntityListener> listeners = new LinkedList<>();
    private final List<Runnable> commandQueue = new ArrayList<>();

    // Instead of creating entities directly, queue them
    public void queueEntity(Runnable createFn) {
        commandQueue.add(createFn);
    }

    // Calls at the END of your game loop, after all systems have updated
    public void flushCommandQueue() {
        // Commands are allowed to queue more commands (e.g. removing a parent
        // removes its children). Drain in batches instead of iterating
        // commandQueue directly so those additions do not cause a
        // ConcurrentModificationException, and so they are flushed too.
        while (!commandQueue.isEmpty()) {
            List<Runnable> batch = new ArrayList<>(commandQueue);
            commandQueue.clear();
            for (Runnable cmd : batch) {
                cmd.run();
            }
        }
    }

    // Create a new entity
    public UUID instantiate() {
        UUID uuid = UUID.randomUUID();
        queueEntity(()-> {
                entities.add(uuid);
            });
        return uuid;
    }

    // Add a system
		public void addSystem(UpdateSystem system) {
				if(system instanceof EntityListener && !listeners.contains(system)) listeners.add((EntityListener)system);
				
				for(EntityListener listener: listeners) listener.onSystemAdded(system);
				updateSystems.add(system);
		}

		public <T extends Component> void removeComponent(UUID id, Class<T> compClass) {
        queueEntity(()->{
                Map<Class<?>, Component> entityComponents = components.get(id);
                if (entityComponents == null) return;

                Component removed = entityComponents.remove(compClass);
                if (removed == null) return;

                for (EntityListener listener : listeners) listener.onComponentRemoved(id, removed);
                if (entityComponents.isEmpty()) components.remove(id);
        });
		}


    // Add a component to an entity
		public <T extends Component> void addComponent(UUID entityId, T component) {
        queueEntity(()->{
                for(EntityListener listener: listeners) listener.onComponentAdded(entityId, component);
                components.computeIfAbsent(entityId, id -> new HashMap<>())
                    .put(component.getClass(), component);
            });
    }

    // Get a component from an entity
		public <T> T getComponent(UUID id, Class<T> componentClass) {

				Map<Class<?>, Component> entityComponents = components.get(id);
				if (entityComponents == null)
						return null;
				Component comp = entityComponents.get(componentClass);
				if (componentClass.isInstance(comp))
						return componentClass.cast(comp);
				return null;
		}

		public List<Component> getComponents(UUID id) {
				Map<Class<?>, Component> entityComponents = components.get(id);
				if (entityComponents == null)
						return new LinkedList<>();
				return new LinkedList<Component>(entityComponents.values());
		}
		
    // Get all entities
		public List<UUID> getEntities() {
				return entities;
		}

		public void removeEntity(UUID id) {
        queueEntity(()->removeEntityImmediate(id, new HashSet<>()));
		}

		// Removes an entity and its entire subtree directly. Runs inside the
		// command queue flush, so it must not queue further remove/removeComponent
		// calls itself.
		private void removeEntityImmediate(UUID id, Set<UUID> visiting) {
				if (id == null || !entities.contains(id)) return;
				// Guard against malformed parent chains that contain a cycle.
				if (!visiting.add(id)) return;

				// Snapshot children first: recursive removal mutates entities.
				List<UUID> children = new ArrayList<>();
				for (UUID uid : entities) {
						if (uid.equals(id)) continue;
						ParentComponent p = getComponent(uid, ParentComponent.class);
						if (p != null && id.equals(p.parentId)) children.add(uid);
				}
				for (UUID child : children) {
						removeEntityImmediate(child, visiting);
				}

				Map<Class<?>, Component> entityComponents = components.remove(id);
				if (entityComponents != null) {
						for (Component comp : new ArrayList<>(entityComponents.values())) {
								for (EntityListener listener : listeners) listener.onComponentRemoved(id, comp);
						}
				}

				entities.remove(id);
				visiting.remove(id);
		}

		public void start() {
        for (UpdateSystem system : updateSystems) {
            system.start(this);
        }
		}
    // Main update loop: call all systems
		public void update(float deltaTime) {

				for (UpdateSystem system : updateSystems) {
						try{
								system.update(this, deltaTime);
						} catch(Exception e ){e.printStackTrace();}
        }
        flushCommandQueue();
    }


    @Override
    public JsonObject serialize() {
        JsonObject ecsJson = new JsonObject();
        JsonArray entitiesArray = new JsonArray();

        for (UUID id : entities) {
            JsonObject entityJson = new JsonObject();
            entityJson.addProperty("id", id.toString());

            JsonArray componentsArray = new JsonArray();

            Map<Class<?>, Component> entityComponents = components.get(id);
            if (entityComponents != null) {
                for (Component comp : entityComponents.values()) {
                    JsonObject compJson = new JsonObject();
                    compJson.addProperty("type", comp.getClass().getName());

                    // Each component must implement SerializableComponent
                    if (comp instanceof SerializableComponent serializable) {
                        compJson.add("data", serializable.serialize());
                    }

                    componentsArray.add(compJson);
                }
            }

            entityJson.add("components", componentsArray);
            entitiesArray.add(entityJson);
        }

        ecsJson.add("entities", entitiesArray);
        return ecsJson;
    }

    @Override
    public void deserialize(JsonObject data) {
        components.clear();
        entities.clear();

        JsonArray entitiesArray = data.getAsJsonArray("entities");
        for (var e : entitiesArray) {
            JsonObject entityJson = e.getAsJsonObject();
            UUID id = UUID.fromString(entityJson.get("id").getAsString());
            entities.add(id);

            Map<Class<?>, Component> comps = new HashMap<>();
            JsonArray componentsArray = entityJson.getAsJsonArray("components");

            for (var c : componentsArray) {
                JsonObject compJson = c.getAsJsonObject();
                String type = compJson.get("type").getAsString();

                try {
                    Class<?> clazz = Class.forName(type);
                    Object instance = clazz.getDeclaredConstructor().newInstance();

                    if (instance instanceof SerializableComponent serializable) {
                        serializable.deserialize(compJson.getAsJsonObject("data"));
                        comps.put(clazz, (Component) instance);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }

            components.put(id, comps);
        }
    }


    public interface Component {}

}
