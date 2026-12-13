import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { userAPI } from '../api/user';
import { useToast } from '../context/ToastContext';
import UserHeader from '../components/Header';
import { User, Mail, Phone, Loader2 } from 'lucide-react';
import DriverHeader from '../components/DriverHeader';

const Profile = () => {
    const { user, updateProfile } = useAuth();
    const { success, error } = useToast();

    const [isEditing, setIsEditing] = useState(false);
    const [loading, setLoading] = useState(false);
    const [profileData, setProfileData] = useState({
        firstName: '',
        lastName: '',
        phoneNumber: '',
    });
    const [ready, setReady] = useState(false);
    const isDriver = user?.roles?.includes('DRIVER');
    const Header = isDriver ? DriverHeader : UserHeader;

    useEffect(() => {
        let current = true;
        setReady(false);
        userAPI.getProfile().then(profile => {
            if (!current) return;
            setProfileData({
                firstName: profile.firstName ?? '',
                lastName: profile.lastName ?? '',
                phoneNumber: profile.phoneNumber ?? '',
            });
            setReady(true);
        }).catch(() => {
            if (current) error('Failed to load profile. Reload to try again.');
        });
        return () => { current = false; };
    }, [user?.id, error]);

    const handleInputChange = (e) => {
        setProfileData({ ...profileData, [e.target.name]: e.target.value });
    };

    const handleSave = async () => {
        setLoading(true);
        try {
            const saved = await userAPI.updateProfile(profileData);
            updateProfile(saved);
            success('Profile updated successfully!');
            setIsEditing(false);
        } catch (err) {
            error('Failed to update profile.');
        } finally {
            setLoading(false);
        }
    };

    if (!user) return null;

    return (
        <>
            <Header />
            <div className="page-container">
                <div className="page-content py-8 sm:py-12 max-w-4xl">
                    <div className="page-header flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                        <div>
                            <h1 className="page-title">My Profile</h1>
                            <p className="page-subtitle">Manage your personal information</p>
                        </div>
                        <button
                            onClick={() => isEditing ? handleSave() : setIsEditing(true)}
                            disabled={loading || !ready}
                            className={isEditing ? "btn-success" : "btn-secondary"}
                        >
                            {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : (isEditing ? 'Save Changes' : 'Edit Profile')}
                        </button>
                    </div>

                    <div className="grid lg:grid-cols-3 gap-8">
                        {/* Account */}
                        <div className="lg:col-span-1 space-y-6">
                            <div className="card p-6 flex flex-col items-center text-center">
                                <div className="relative mb-4">
                                    <div className="w-32 h-32 rounded-full bg-brand-100 dark:bg-brand-900/30 flex items-center justify-center border-4 border-white dark:border-surface-800 shadow-lg overflow-hidden">
                                        <User className="w-16 h-16 text-brand-600 dark:text-brand-400" />
                                    </div>
                                </div>
                                <h2 className="text-xl font-bold text-surface-900 dark:text-white">{isEditing ? user.username : profileData.firstName + ' ' + profileData.lastName}</h2>
                                <p className="text-sm text-surface-500 dark:text-surface-400 mb-4">@{user.username}</p>
                                <span className={`badge ${isDriver ? 'badge-info' : 'badge-neutral'} uppercase tracking-wider`}>
                                    {isDriver ? 'Driver Account' : 'Rider Account'}
                                </span>
                            </div>

                        </div>

                        {/* Form Column */}
                        <div className="lg:col-span-2 space-y-6">
                            <div className="card p-6 sm:p-8">
                                <h2 className="text-lg font-bold text-surface-900 dark:text-white mb-6">Personal Details</h2>
                                <div className="space-y-5">
                                    <div className="grid sm:grid-cols-2 gap-5">
                                        <div>
                                            <label className="input-label">First Name</label>
                                            <div className="relative">
                                                <User className="absolute left-4 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400" />
                                                <input
                                                    type="text" name="firstName"
                                                    value={profileData.firstName} onChange={handleInputChange}
                                                    disabled={!isEditing || loading}
                                                    className={`input pl-11 ${!isEditing ? 'bg-surface-50 dark:bg-surface-900/50 cursor-not-allowed text-surface-600 dark:text-surface-400 border-transparent' : ''}`}
                                                />
                                            </div>
                                        </div>
                                        <div>
                                            <label className="input-label">Last Name</label>
                                            <div className="relative">
                                                <User className="absolute left-4 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400" />
                                                <input
                                                    type="text" name="lastName"
                                                    value={profileData.lastName} onChange={handleInputChange}
                                                    disabled={!isEditing || loading}
                                                    className={`input pl-11 ${!isEditing ? 'bg-surface-50 dark:bg-surface-900/50 cursor-not-allowed text-surface-600 dark:text-surface-400 border-transparent' : ''}`}
                                                />
                                            </div>
                                        </div>
                                    </div>

                                    <div>
                                        <label className="input-label">Email Address</label>
                                        <div className="relative">
                                            <Mail className="absolute left-4 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400" />
                                            <input
                                                type="email" value={user.email} disabled
                                                className="input pl-11 bg-surface-50 dark:bg-surface-900/50 cursor-not-allowed text-surface-500 dark:text-surface-400 border-transparent"
                                            />
                                        </div>
                                        <p className="text-xs text-surface-400 mt-1.5">Email address cannot be changed.</p>
                                    </div>

                                    <div>
                                        <label className="input-label">Phone Number</label>
                                        <div className="relative">
                                            <Phone className="absolute left-4 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400" />
                                            <input
                                                type="tel" name="phoneNumber"
                                                value={profileData.phoneNumber} onChange={handleInputChange}
                                                disabled={!isEditing || loading}
                                                className={`input pl-11 ${!isEditing ? 'bg-surface-50 dark:bg-surface-900/50 cursor-not-allowed text-surface-600 dark:text-surface-400 border-transparent' : ''}`}
                                            />
                                        </div>
                                    </div>
                                </div>
                            </div>

                        </div>
                    </div>
                </div>
            </div>
        </>
    );
};

export default Profile;
