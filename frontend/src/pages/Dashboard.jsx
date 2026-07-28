import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { getMyGroups, createGroup } from '../api/groupApi';
import './Dashboard.css';

function Dashboard() {
    const { user, logout } = useAuth();
    const navigate = useNavigate();

    const [groups, setGroups] = useState([]);
    const [loading, setLoading] = useState(true);
    const [showModal, setShowModal] = useState(false);
    const [name, setName] = useState('');
    const [description, setDescription] = useState('');
    const [submitting, setSubmitting] = useState(false);

    const fetchGroups = async () => {
        try {
            const response = await getMyGroups();
            setGroups(response.data);
        } catch (err) {
            console.error('Failed to load groups', err);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchGroups();
    }, []);

    const handleCreateGroup = async (e) => {
        e.preventDefault();
        setSubmitting(true);
        try {
            await createGroup({ name, description });
            setShowModal(false);
            setName('');
            setDescription('');
            fetchGroups();
        } catch (err) {
            alert(err.response?.data?.error || 'Failed to create group');
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className="dash-page">
            <header className="dash-header">
                <div className="dash-logo">Settle Up</div>
                <div className="dash-user">
                    <span>{user?.name}</span>
                    <button className="dash-logout" onClick={logout}>Log out</button>
                </div>
            </header>

            <div className="dash-body">
                <div className="dash-top-row">
                    <div>
                        <h1>Your groups</h1>
                        <p>Trips, flats, and hangouts you're splitting costs for.</p>
                    </div>
                    <button className="dash-new-btn" onClick={() => setShowModal(true)}>
                        + New group
                    </button>
                </div>

                {loading ? (
                    <p>Loading...</p>
                ) : groups.length === 0 ? (
                    <div className="empty-state">
                        <h3>No groups yet</h3>
                        <p>Create your first group to start splitting expenses.</p>
                    </div>
                ) : (
                    <div className="groups-grid">
                        {groups.map((group) => (
                            <div
                                key={group.id}
                                className="group-card"
                                onClick={() => navigate(`/groups/${group.id}`)}
                            >
                                <h3>{group.name}</h3>
                                <p>{group.description || 'No description'}</p>
                                <div className="group-card-meta">
                                    <span>{group.members.length} member{group.members.length !== 1 ? 's' : ''}</span>
                                    <span className="group-card-owner">
                                        {group.ownerId === user?.userId ? 'Owner' : group.ownerName}
                                    </span>
                                </div>
                            </div>
                        ))}
                    </div>
                )}
            </div>

            {showModal && (
                <div className="modal-overlay" onClick={() => setShowModal(false)}>
                    <div className="modal-card" onClick={(e) => e.stopPropagation()}>
                        <h2>Create a group</h2>
                        <form onSubmit={handleCreateGroup} className="auth-form">
                            <label>
                                Name
                                <input
                                    type="text"
                                    value={name}
                                    onChange={(e) => setName(e.target.value)}
                                    placeholder="e.g. Goa Trip"
                                    required
                                />
                            </label>
                            <label>
                                Description (optional)
                                <input
                                    type="text"
                                    value={description}
                                    onChange={(e) => setDescription(e.target.value)}
                                    placeholder="What's this for?"
                                />
                            </label>
                            <div className="modal-actions">
                                <button
                                    type="button"
                                    className="modal-cancel"
                                    onClick={() => setShowModal(false)}
                                >
                                    Cancel
                                </button>
                                <button type="submit" className="modal-submit" disabled={submitting}>
                                    {submitting ? 'Creating...' : 'Create'}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}

export default Dashboard;